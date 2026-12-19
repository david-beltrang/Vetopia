# Funcionalidades nuevas de Vetopia

Este documento explica las capacidades agregadas al proyecto y cómo se conectan unas con otras: descarga del historial clínico, facturas, confirmación de pago, correos, configuración de la tarifa diaria, reportes del administrador y portal de pago del dueño/cliente.

La idea central es que **el backend es la única fuente de verdad**. El frontend muestra datos y envía peticiones, pero nunca confirma un pago por su cuenta.

---

## 1. Resumen de funcionalidades

| Funcionalidad | Quién la usa | Resultado visible |
|---|---|---|
| Descargar historial clínico | Veterinario en la ficha clínica; cliente en el detalle de su mascota | PDF o Excel con tratamientos, datos de la mascota y total |
| Emitir y descargar facturas | Veterinario al dar de alta; cliente desde “Mis cuentas de cobro” | Factura PDF con importes congelados al momento del alta |
| Confirmar pago y descargar comprobante | Cliente/dueño desde su portal | Estado `PAGADA`, referencia de pago y comprobante PDF |
| Enviar correos de cuenta y confirmación | Automático al facturar; manual desde ficha clínica | Correo con enlace al portal del cliente y confirmación tras pagar |
| Configurar la tarifa diaria | Administrador | Valor usado para calcular nuevas facturas |
| Reportes administrativos | Administrador en el dashboard | Ventas, cobros e inventario en PDF/Excel + resumen de cobros |
| Portal del dueño/cliente | Usuario con rol `CLIENTE` | Lista de cuentas, detalle, pago y descargas |

> **Importante:** no hay pasarela externa, credenciales de pago, webhooks, comisiones ni movimientos de dinero. El backend registra la confirmación y genera una referencia propia. La interfaz, los correos, los PDF y las URL no muestran esa condición.

---

## 2. Arquitectura general

### 2.1 Capas

```text
Angular (Angular 19)
  ├── Componentes/páginas
  ├── Guards + interceptor JWT
  └── Services HttpClient ──HTTP/JSON o Blob──> Spring Boot REST

Spring Boot (Java 17)
  ├── Controllers REST (/api/**)
  ├── Servicios de negocio y reglas de acceso
  ├── Repositorios JPA / H2
  ├── Generadores PDF y XLSX
  ├── Eventos de dominio
  └── Listener de correo (Spring Mail)
```

### 2.2 Comunicación

1. El usuario inicia sesión en Angular.
2. `AuthService` llama a `POST /auth/login`, obtiene el rol y luego pide un JWT a `/dueno/login` o `/veterinario/login`.
3. El token, el rol y el id se guardan en `localStorage` (`token`, `rol`, `userId`).
4. `authInterceptor` agrega `Authorization: Bearer <JWT>` a cada petición.
5. `JWTAuthenticationFilter` valida el token en Spring Security y llena el `SecurityContext`.
6. Los controladores reciben la petición, delegan en servicios y devuelven DTO o bytes de archivo.
7. Los servicios publican eventos; `CuentaCobroMailListener` reacciona y envía correos.

```text
Componente Angular
   |  (service)
   v
HttpClient  -- Bearer JWT -->  Controller REST
                                   |
                                   v
                             Service + reglas
                              /          \
                             v            v
                         Repositorio    Evento
                             |            |
                             v            v
                             H2        Listener -> SMTP
```

### 2.3 Descarga de archivos

Hay dos estrategias según el caso:

- **Factura y comprobante:** el backend responde `application/pdf` con `Content-Disposition: attachment; filename="factura-X.pdf"` o `comprobante-X.pdf`. `FacturacionService` y `CobroService` piden la respuesta como `blob` y usan `descargarArchivo`.
- **Reportes:** `ReporteRestController` construye la cabecera desde `ArchivoGenerado` (`nombre`, `contentType`, `contenido`) y agrega `Cache-Control: no-store`. `ReportesService` lee el nombre del `Content-Disposition` y usa un nombre por defecto si no viene.

### 2.4 Tecnologías usadas

| Parte | Tecnologías |
|---|---|
| Backend | Spring Boot 3.5.4, Java 17, Spring MVC, Spring Data JPA/Hibernate, H2 2.2.224, Spring Security + JWT, Spring Mail, Springdoc OpenAPI, OpenPDF 2.0.4, Apache POI 5.2.3 |
| Frontend | Angular 19 (componentes standalone), RxJS 7.8, Angular Router, HttpClient, Tailwind CSS 4, TypeScript 5.7 |
| Persistencia | H2 en memoria (`jdbc:h2:mem:vetopia`) en todos los perfiles |
| Puertos | Backend `8090`, frontend Angular `4200` (`API_URL = http://localhost:8090`) |

---

## 3. Roles y seguridad

### 3.1 Correspondencia de roles

El frontend y el backend usan nombres distintos para el mismo usuario:

| Angular (`localStorage.rol`) | Autoridad JWT en backend | Uso |
|---|---|---|
| `CLIENTE` | `DUENO` | Portal del dueño: cuentas, pago, historial de sus mascotas |
| `VETERINARIO` | `VETERINARIO` | Ficha clínica, facturación, reenvío de cuentas |
| `ADMINISTRADOR` | `ADMIN` | Configuración, dashboard y reportes |

### 3.2 Dónde se aplica

- **Frontend:** `authGuard` exige sesión y `rolGuard([...])` decide si la ruta es visible.
- **Backend:** `SecurityConfig` exige JWT y autoridad por prefijo de URL:
  - `/api/cliente/**` → `DUENO`.
  - `/api/admin/**` → `ADMIN`.
  - `POST /api/veterinario/**` → `VETERINARIO`.
  - `/api/reportes/ventas/**`, `/api/reportes/inventario/**`, `/api/reportes/cobros` → `ADMIN`.
  - `/api/reportes/mascotas/*/historial`, facturas y cuenta → autenticado, con validación extra en el servicio.
- **Servicios:** `AccesoMascotaService.verificarAcceso` permite al personal ver cualquier mascota, pero al dueño solo las suyas. `AccesoAdministradorService.verificarAdmin` protege los reportes incluso si se invocan desde otros controladores.
- **CRUD legacy (sin prefijo `/api`):** también exigen JWT. Escribir clientes/mascotas requiere `VETERINARIO`; escribir o eliminar veterinarios y drogas requiere `ADMIN`; los `/dashboard/**` y `/administrador/**` son solo de `ADMIN`; las citas separan por rol (`DUENO` agenda/cancela, `VETERINARIO` gestiona su agenda, `ADMIN` administra y cancela). Por defecto, cualquier ruta no listada exige sesión (`anyRequest().authenticated()`).

---

## 4. Mapa de rutas y endpoints

### 4.1 Rutas del frontend

| Rol | Ruta | Componente |
|---|---|---|
| Cliente | `/cliente/mascotas/detalle` | `DetalleMascotaComponent` (descarga de historial) |
| Cliente | `/cliente/cuentas` | `ListarCuentasClienteComponent` |
| Cliente | `/cliente/cuentas/:facturaId` | `DetalleCuentaClienteComponent` |
| Cliente | `/cliente/pagos/:facturaId` | `PagoSimuladoComponent` |
| Veterinario | `/veterinario/mascotas/ficha/:id` | `FichaClinicaComponent` (historial, cuenta, facturas, reenvío) |
| Administrador | `/admin/dashboard` | `DashboardComponent` → `PanelReportesComponent` |
| Administrador | `/admin/configuracion` | `ConfiguracionComponent` |

### 4.2 Endpoints nuevos

| Método | Endpoint | Acceso | Uso |
|---|---|---|---|
| `GET` | `/api/reportes/mascotas/{id}/historial?formato=pdf\|xlsx` | Autenticado + propiedad | Descargar historial clínico |
| `GET` | `/api/reportes/ventas?mes=&anio=&formato=` | `ADMIN` | Reporte de ventas |
| `GET` | `/api/reportes/cobros?mes=&anio=&formato=` | `ADMIN` | Reporte de cobros |
| `GET` | `/api/reportes/inventario?formato=` | `ADMIN` | Inventario actual |
| `GET` | `/api/mascotas/{id}/cuenta` | `VETERINARIO` | Cuenta parcial antes de dar de alta |
| `POST` | `/api/mascotas/{id}/alta` | `VETERINARIO` | Da de alta y emite factura |
| `GET` | `/api/mascotas/{id}/facturas` | Autenticado + propiedad | Lista de facturas de una mascota |
| `GET` | `/api/facturas/{id}` | Autenticado + propiedad | Detalle de factura |
| `GET` | `/api/facturas/{id}/pdf` | Autenticado + propiedad | PDF de factura |
| `GET` | `/api/cliente/cuentas` | `DUENO` | Cuentas del cliente autenticado |
| `GET` | `/api/cliente/cuentas/{facturaId}` | `DUENO` | Detalle de una cuenta |
| `POST` | `/api/cliente/cuentas/{facturaId}/pagar` | `DUENO` | Confirma el pago |
| `GET` | `/api/cliente/cuentas/{facturaId}/comprobante` | `DUENO` | PDF del comprobante |
| `POST` | `/api/veterinario/facturas/{id}/reenviar-cuenta` | `VETERINARIO` | Reenvía el correo |
| `POST` | `/api/admin/facturas/{id}/reenviar-cuenta` | `ADMIN` | Reenvía el correo |
| `GET` | `/api/admin/cobros/resumen` | `ADMIN` | Indicadores de cobros |
| `GET` | `/api/admin/configuracion/tarifa` | `ADMIN` | Consulta tarifa diaria |
| `PUT` | `/api/admin/configuracion/tarifa` | `ADMIN` | Actualiza tarifa diaria |
| `GET` | `/api/admin/configuracion/frontend-url` | `ADMIN` | URL usada en correos |

---

## 5. Funcionalidades en detalle

### 5.1 Descargar historial clínico

**Dónde se usa**

- Veterinario: ficha clínica, botón “Historial clínico”.
- Cliente: detalle de su mascota, botón “Historial de la mascota”.
- Componente reutilizable: `BotonExportarComponent` ofrece los botones **PDF** y **Excel**.

**Flujo**

1. El componente llama a `ReportesService.descargarHistorial(mascotaId, formato)`.
2. Se pide `GET /api/reportes/mascotas/{id}/historial?formato=pdf|xlsx`.
3. `ReporteService.generarHistorial` valida propiedad con `AccesoMascotaService`.
4. `HistorialMascotaReporteBuilder` construye un `ReporteTabular` con:
   - Datos de la mascota y del dueño.
   - Columnas: Fecha, Medicamento, Veterinario, Precio y Factura.
   - Fila de total cuando hay tratamientos.
   - Mensaje “Esta mascota aún no tiene tratamientos registrados.” cuando está vacío.
5. `GeneradorReporteFactory` elige `PdfGeneradorReporte` u `ExcelGeneradorReporte`.
6. El navegador guarda el archivo con un nombre tipo `historial_<mascota>_<fecha>.pdf`.

**Seguridad:** un cliente solo puede descargar el historial de sus propias mascotas; el personal ve todas.

---

### 5.2 Facturas

**Cálculo y emisión**

`FacturacionServiceImpl` calcula la cuenta con:

```text
días de estadía = max(1, fechaAlta - fechaIngreso)
subtotal estadía = días * tarifaDiaria
subtotal tratamientos = suma(precioUnitario de tratamientos no facturados)
total = subtotal estadía + subtotal tratamientos
```

Al dar de alta:

1. Se calcula la cuenta con la tarifa vigente.
2. La mascota pasa a `INACTIVO` y se le asigna `fechaAlta`.
3. Se guarda la `Factura` con `estadoCobro = PENDIENTE`.
4. Los tratamientos no facturados se asocian a esa factura.
5. Se publica `MascotaDadaDeAltaEvent`.

La entidad `Factura` copia `tarifaDiaria`, subtotales y total. Por eso cambiar la tarifa después **no altera** facturas ya emitidas.

**Consulta y descarga**

- `GET /api/mascotas/{id}/facturas` → resumen para la ficha clínica.
- `GET /api/facturas/{id}` → detalle con tratamientos.
- `GET /api/facturas/{id}/pdf` → `FacturaPdfGenerator` produce `factura-{id}.pdf`.

El PDF incluye encabezado, datos de facturación, tratamientos y resumen de importes. El frontend usa `FacturacionService` y el componente `FacturasMascotaComponent` en la ficha clínica; el dueño también puede descargar la factura desde el detalle de su cuenta.

---

### 5.3 Pago interno y comprobante

Es una confirmación registrada por el servidor. No hay carga de dinero, tarjeta ni proveedor externo.

**Estados**

| Enum interno | Etiqueta para el cliente | Etiqueta para personal/admin |
|---|---|---|
| `PENDIENTE` | Pendiente | Pendiente |
| `ENVIADA` | **Recibida** | Enviada |
| `PAGADA` | Pagada | Pagada |

El cliente no envía la cuenta: la recibe. Por eso `ENVIADA` se lee **Recibida** en su portal.

**Flujo de pago**

```text
Cliente pulsa Pagar
  -> /cliente/pagos/:facturaId
  -> POST /api/cliente/cuentas/{facturaId}/pagar
  -> CobroServiceImpl valida propiedad, estado y total
  -> marcarPagada(...) actualiza de forma condicional
  -> publica PagoConfirmadoEvent
  -> devuelve ComprobantePagoDTO
  -> Cliente descarga comprobante PDF
```

**Reglas importantes**

- Se valida que la factura pertenezca al dueño autenticado (`AccesoMascotaService` + comparación de id de dueño).
- Si ya está `PAGADA`, se devuelve el comprobante existente con el mensaje “Este pago ya fue confirmado anteriormente.”
- Si `total <= 0`, se lanza `ReglaNegocioException`.
- `FacturaRepository.marcarPagada(...)` usa `WHERE estadoCobro <> PAGADA`; si otra petición gana el doble clic, se recupera la factura ya pagada y se devuelve su comprobante.
- `@Version` en `Factura` es una segunda barrera de concurrencia.
- Se guardan `fechaPago`, `referenciaPago` y `valorPagado`.
- La referencia tiene el formato `VT-{facturaId}-{UUID corto}` y es la misma en el comprobante y en el correo.

**Comprobante**

`GET /api/cliente/cuentas/{facturaId}/comprobante` genera un PDF con referencia, factura, valor, fecha y mensaje de confirmación. Internamente existe un proveedor propio que solo produce la referencia; sus nombres de clase/método son detalles técnicos y no aparecen en la interfaz.

---

### 5.4 Envío de correos

`CuentaCobroMailListener` escucha tres eventos:

| Evento | Cuándo se publica | Acción |
|---|---|---|
| `MascotaDadaDeAltaEvent` | Al emitir la factura | Envía la cuenta de cobro y llama a `registrarEnvio` |
| `CuentaCobroEnviadaEvent` | Reenvío manual de veterinario/admin | Vuelve a enviar la cuenta |
| `PagoConfirmadoEvent` | Tras confirmar el pago | Envía la confirmación con la referencia |

**Contenido**

- Cuenta: asunto `Vetopia - Cuenta de cobro Nro. X`, total y enlace `${app.frontend.url}/cliente/cuentas/{facturaId}`.
- Confirmación: asunto `Vetopia - Pago confirmado Nro. X`, referencia y enlace al detalle de la cuenta.
- El enlace exige login: las rutas del portal están protegidas por `authGuard` y `rolGuard(['CLIENTE'])`.

**Resiliencia**

- `JavaMailSender` se inyecta como opcional: si no hay SMTP configurado, la aplicación arranca igual y solo registra un aviso.
- Cada envío está en `try/catch`: un fallo SMTP no rompe la facturación ni el pago.
- `app.correo.enabled=false` desactiva los envíos.
- `registrarEnvio` actualiza `estadoCobro = ENVIADA`, `fechaEnvioCuenta` e `intentosEnvio`, salvo que ya esté pagada.

---

### 5.5 Configuración de la tarifa diaria

**UI:** `/admin/configuracion` → `ConfiguracionComponent`.

- Formulario reactivo con validación `required` y `min(0)`.
- Muestra la tarifa vigente en COP y permite guardarla.
- También muestra la URL del portal que se incluye en los correos.

**Backend**

- `ConfiguracionRestController` expone `GET/PUT /api/admin/configuracion/tarifa` y `GET /frontend-url`.
- `ConfiguracionServiceImpl` trabaja con la fila única `id = 1` de `ConfiguracionClinica`.
- Rechaza valores nulos o negativos con `ParametroInvalidoException`.
- Si falta la fila, lanza `RecursoNoEncontradoException`.

**Efecto:** la tarifa se usa al calcular cuentas nuevas. Las facturas ya emitidas conservan su propio valor copiado.

---

### 5.6 Reportes en el administrador

**UI:** `/admin/dashboard` → `PanelReportesComponent`.

Muestra cuatro bloques:

1. **Ventas por medicamento:** selección de Mes/Año y botones PDF/Excel.
2. **Inventario actual:** productos bajo umbral primero y resaltados.
3. **Cobros:** resumen + exportación del mes.
4. **KPIs de cobros:** pendientes, recibidas/enviadas, pagadas y valor pendiente.

**Backend**

- `ReporteService` verifica permisos, aplica mes/año por omisión (mes actual según `relojReportes` y `app.zona-horaria`) y rechaza meses fuera de 1-12, años < 2000 y meses futuros.
- `CobrosReporteBuilder` construye el reporte mensual desde facturas.
- `GeneradorReporteFactory` selecciona PDF u XLSX.
- `app.reportes.max-filas=10000` limita el detalle de ventas e inventario.

**Resumen de cobros**

`GET /api/admin/cobros/resumen` devuelve `CobroResumenDTO` con cuentas por estado y `totalPendiente`. El panel lo consume mediante `CobroService.obtenerResumenAdmin()`. Las facturas sembradas por `DataLoader` llevan `esDemo = true` y **se excluyen de estos contadores**; siguen disponibles para los reportes PDF/Excel.

---

### 5.7 Portal del dueño/cliente

**Rutas**

- `/cliente/cuentas`: tabla con factura, mascota, fecha, total, estado y botón “Ver cuenta”.
- `/cliente/cuentas/:facturaId`: detalle, total, referencia si está pagada, botones “Pagar”, “Descargar comprobante” y “Descargar factura”.
- `/cliente/pagos/:facturaId`: confirmación del pago.

**Componentes**

- `ListarCuentasClienteComponent`
- `DetalleCuentaClienteComponent`
- `PagoSimuladoComponent`

**Servicio**

`CobroService` llama a `/api/cliente/cuentas...`, usa el JWT del interceptor y transforma las respuestas PDF en descargas del navegador.

**Datos que recibe el frontend**

`CuentaCobroDTO` incluye `facturaId`, `mascotaId`, `mascotaNombre`, `duenoNombre`, `duenoCorreo`, `fechaEmision`, `total`, `estadoCobro`, `puedePagar`, `referenciaPago` y `fechaPago`.

`puedePagar` es `true` solo si no está pagada y el total es mayor que cero.

---

## 6. Modelo de datos usado

La funcionalidad **reutiliza la entidad `Factura`**; no existe una entidad duplicada de “cuenta de cobro”. La cuenta es la vista que el cliente tiene de su factura.

Campos relevantes de `Factura`:

| Campo | Uso |
|---|---|
| `mascota` | Relación para validar propiedad |
| `fechaEmision`, `diasEstadia`, `tarifaDiaria` | Datos de la factura |
| `subtotalEstadia`, `subtotalTratamientos`, `total` | Importes congelados |
| `estadoCobro` | `PENDIENTE`, `ENVIADA`, `PAGADA` |
| `fechaEnvioCuenta`, `intentosEnvio` | Control de correos |
| `fechaPago`, `referenciaPago`, `valorPagado` | Confirmación del pago |
| `version` | Control de concurrencia |
| `esDemo` | Marca las facturas semilla; las excluye del resumen admin sin borrarlas de los reportes |

`DataLoader` precarga facturas de ejemplo con estados mixtos y referencias `VT-DEMO-...` para poder probar los tres estados sin emitir facturas nuevas. Esas facturas también siembran varias alertas de inventario (medicamentos con existencias bajo su umbral).

---

## 7. Configuración y arranque

### 7.1 Propiedades globales

El bloque común de `src/main/resources/application.properties` debe estar **antes del primer `#---`**. Los documentos posteriores solo se cargan si su perfil está activo.

Propiedades importantes:

```properties
jwt.secret=${JWT_SECRET:...}
app.zona-horaria=America/Bogota
spring.mail.host=${MAIL_HOST:localhost}
spring.mail.port=${MAIL_PORT:25}
spring.mail.username=${MAIL_USERNAME:}
spring.mail.password=${MAIL_PASSWORD:}
app.correo.enabled=${CORREO_ENABLED:true}
app.correo.remitente=${CORREO_REMITENTE:no-reply@vetopia.com}
app.frontend.url=${FRONTEND_URL:http://localhost:4200}
app.reportes.max-filas=10000
app.clinica.nombre=${CLINICA_NOMBRE:Vetopia}
```

Para desarrollo con Mailtrap, usar `application-example.properties` como guía y definir `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME` y `MAIL_PASSWORD` como variables de entorno. Nunca guardar credenciales en el repositorio.

**Sugerencia de especialidad al agendar.** El endpoint `POST /cita/clasificar-motivo` usa OpenRouter. Sin `OPENROUTER_API_KEY` el backend no llama al proveedor y responde `requiereSeleccionManual: true`, así que la pantalla no recomienda nada. Definir las variables **en el proceso del backend y reiniciarlo** (ponerlas en la terminal no alcanza si el backend ya estaba corriendo desde el IDE):

```powershell
$env:OPENROUTER_API_KEY = "tu-clave"
$env:OPENROUTER_MODEL = "nvidia/nemotron-3-ultra-550b-a55b:free"
mvn spring-boot:run
```

El modelo indicado es de razonamiento y puede tardar varios segundos. Por eso el backend tiene timeouts de 4 s de conexión y 12 s de lectura, y el frontend corta la petición a los 15 s para que el botón nunca quede en «Analizando…». Los logs de `ClasificadorMotivoCita`, `CitaServiceImpl` y `CitaRestController` indican si la clave está presente, qué modelo se usó, cuánto tardó y por qué no hubo recomendación. La clave nunca se escribe en los logs.

### 7.2 Perfiles

| Perfil | Base de datos | Observación |
|---|---|---|
| `default` | `jdbc:h2:mem:vetopia` | En memoria; dos JVMs no se bloquean entre sí |
| `test` | `jdbc:h2:mem:vetopia-test` | En memoria; se usa para pruebas |

### 7.3 Comandos

```bash
# Frontend
npm start                              # http://localhost:4200
npx ng build --configuration development

# Backend
mvn spring-boot:run                    # http://localhost:8090
mvn spring-boot:run -Dspring-boot.run.profiles=test

# Documentación API
http://localhost:8090/swagger-ui.html
```

---

## 8. Recorrido manual completo

1. Iniciar sesión como veterinario.
2. Entrar en una ficha clínica con mascota activa.
3. Ver la cuenta parcial y pulsar **Dar de alta y facturar**.
4. Se emite la factura, se publica el evento y se envía el correo con enlace a `/cliente/cuentas/{facturaId}`.
5. Verificar que la factura aparece en el listado de facturas y se puede descargar en PDF.
6. Iniciar sesión como cliente y abrir **Mis cuentas de cobro**.
7. El estado `ENVIADA` se muestra como **Recibida**.
8. Abrir el detalle, descargar la factura y pulsar **Pagar**.
9. Confirmar en `/cliente/pagos/:facturaId`.
10. Ver la referencia, descargar el comprobante y comprobar que el estado pasó a **Pagada**.
11. Repetir el pago: debe devolver la misma referencia y no duplicar el registro.
12. Como administrador, abrir `/admin/dashboard`, revisar el resumen de cobros y exportar cobros/ventas/inventario.
13. En `/admin/configuracion`, cambiar la tarifa diaria y comprobar que afecta solo a nuevas facturas.

---

## 9. Archivos clave

| Archivo | Responsabilidad |
|---|---|
| `src/main/java/com/vetopia/rest/FacturacionRestController.java` | Cuenta, alta, facturas y PDF |
| `src/main/java/com/vetopia/rest/ReporteRestController.java` | Descarga de reportes |
| `src/main/java/com/vetopia/rest/CobroRestController.java` | Cuentas y pago del portal del cliente |
| `src/main/java/com/vetopia/rest/CuentaCobroAdminRestController.java` | Reenvío y resumen de cobros |
| `src/main/java/com/vetopia/rest/ConfiguracionRestController.java` | Tarifa diaria y URL del portal |
| `src/main/java/com/vetopia/service/facturacion/FacturacionServiceImpl.java` | Cálculo y emisión de facturas |
| `src/main/java/com/vetopia/service/cobro/CobroServiceImpl.java` | Reglas de pago, idempotencia y comprobantes |
| `src/main/java/com/vetopia/notificacion/CuentaCobroMailListener.java` | Eventos y correos |
| `src/main/java/com/vetopia/reportes/service/ReporteService.java` | Orquestación de reportes |
| `src/main/java/com/vetopia/pdf/FacturaPdfGenerator.java` | PDF de factura |
| `src/main/java/com/vetopia/pdf/ComprobantePdfGenerator.java` | PDF de comprobante |
| `src/main/java/com/vetopia/security/SecurityConfig.java` | Reglas JWT por URL |
| `src/app/service/cobro.service.ts` | Cliente HTTP de cuentas y pago |
| `src/app/service/reportes.service.ts` | Descarga de reportes |
| `src/app/service/facturacion.service.ts` | Facturas y tarifa |
| `src/app/app.routes.ts` | Rutas protegidas por rol |
| `src/main/resources/application.properties` | Configuración global y por perfil |

---

## 10. Notas finales

- El frontend usa el rol `CLIENTE`; el JWT backend usa la autoridad `DUENO`. Son el mismo usuario.
- La URL del pago es `/cliente/pagos/:facturaId`; no incluye palabras técnicas.
- Los nombres internos del proveedor y del componente de pago se conservan por compatibilidad, pero no aparecen en pantallas, correos, PDF ni rutas públicas.
- Los correos usan `app.frontend.url`; si ese valor está mal, `CuentaCobroMailListener` avisa en logs al arrancar.
- La verificación realizada incluyó build de Angular, compilación Java con `-parameters` y 69 pruebas backend en verde (más las pruebas E2E con Selenium).
