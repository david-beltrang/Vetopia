# Arranca el backend de Vetopia (puerto 8090) con la clave de OpenRouter.
# La clave se pide por consola si no viene en la variable de entorno:
# nunca se guarda en archivos ni se imprime en los logs.
#
# Uso:  powershell -ExecutionPolicy Bypass -File .\iniciar-backend.ps1

$ErrorActionPreference = 'Continue'
$root = 'C:\Users\abelt\David\Github\Vetopia'
$argsFile = "$env:TEMP\vetopia-app-8090-args.txt"
$appLog = "$env:TEMP\vetopia-8090-app.log"
$errLog = "$env:TEMP\vetopia-8090-app-err.log"

if (-not (Test-Path $argsFile)) {
    Write-Host "No existe el archivo de classpath: $argsFile"
    Write-Host "Compila el backend primero o solicita soporte."
    exit 1
}

# La clave se toma del entorno o se pide por pantalla; no se guarda en disco.
if (-not $env:OPENROUTER_API_KEY) {
    $seguro = Read-Host -AsSecureString 'Pega tu OPENROUTER_API_KEY'
    $bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($seguro)
    $env:OPENROUTER_API_KEY = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr)
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
}
if (-not $env:OPENROUTER_MODEL) {
    $env:OPENROUTER_MODEL = 'nvidia/nemotron-3-ultra-550b-a55b:free'
}

# Detiene cualquier proceso escuchando en el 8090.
Get-NetTCPConnection -LocalPort 8090 -State Listen -ErrorAction SilentlyContinue |
    ForEach-Object { Stop-Process -Id $_.OwningProcess -Force -ErrorAction SilentlyContinue }
for ($i = 0; $i -lt 20; $i++) {
    if (-not (Get-NetTCPConnection -LocalPort 8090 -State Listen -ErrorAction SilentlyContinue)) { break }
    Start-Sleep -Seconds 1
}

# Arranca desacoplado: la clave se hereda como variable de entorno del proceso.
$proc = Start-Process -FilePath java `
    -ArgumentList "@$argsFile" `
    -WorkingDirectory $root `
    -WindowStyle Hidden -PassThru `
    -RedirectStandardOutput $appLog -RedirectStandardError $errLog

Write-Host "Iniciando backend (PID $($proc.Id))..." -NoNewline
$up = $false
for ($i = 0; $i -lt 90; $i++) {
    $r = & curl.exe -s --max-time 2 http://localhost:8090/cita/especialidades 2>$null
    if ($LASTEXITCODE -eq 0 -and $r) { $up = $true; break }
    Start-Sleep -Seconds 1
    Write-Host '.' -NoNewline
}
Write-Host ''

if (-not $up) {
    Write-Host 'El backend no respondio. Revisa los logs:' $appLog
    exit 1
}

Write-Host "Backend arriba en http://localhost:8090 (PID $((Get-NetTCPConnection -LocalPort 8090 -State Listen | Select-Object -First 1 -ExpandProperty OwningProcess)))"

# Confirma que la clave quedo configurada en el proceso (sin imprimirla).
$visible = Select-String -Path $appLog -Pattern 'apiKeyConfigurada=true' -Quiet
$fuga = Select-String -Path $appLog -Pattern 'sk-or-v1-' -Quiet
Write-Host "OpenRouter configurado: $visible | Clave en logs: $fuga"
Write-Host 'Listo. Recuerda: no hagas commit de la clave.'
