# Vetopia

**Vetopia – Hospital Veterinario del Futuro.** Aplicación web de un hospital veterinario con portal del cliente para consulta de mascotas registradas.

El repositorio convive con dos proyectos en la raíz:

- **Backend** — Spring Boot 3.5.4 con Maven y Thymeleaf, siguiendo el patrón de diseño de capas.
- **Frontend** — Angular 19 con Vite y Tailwind CSS 4.

## Citas veterinarias

El portal del cliente permite reservar una o varias mascotas en una misma cita. Cada mascota ocupa 30 minutos; el horario común es de lunes a sábado, 9:00–13:00 y 14:00–18:00 (hora de Bogotá). El backend valida los solapamientos y asigna un veterinario activo de la especialidad requerida, priorizando la menor carga.

El motivo puede clasificarse con OpenRouter. Configura la credencial únicamente en el entorno del proceso Spring Boot; nunca la guardes en el repositorio ni en Angular:

```powershell
$env:OPENROUTER_API_KEY = "<tu-clave-nueva>"
$env:OPENROUTER_MODEL = "nvidia/nemotron-3-ultra-550b-a55b:free"
mvn spring-boot:run
```

Si no hay clave configurada o el proveedor no responde, la interfaz solicita elegir la especialidad manualmente. La sede del mapa es una ubicación de demostración en Chicó, cerca del Parque de la 93.

> El portal conserva la identificación actual mediante `duenoId`, `veterinarioId` y `adminId` en la navegación. Es coherente con el prototipo existente, pero no sustituye autenticación/autorización de servidor para producción.

## Alertas de inventario y facturación

### Alertas de inventario

El dashboard del administrador muestra los medicamentos (`Droga`) cuyas unidades disponibles están **en o por debajo de su umbral mínimo**. Cada fila indica el consumo de los últimos 30 días y una cantidad sugerida a reabastecer: se toma `máximo(0, consumo - disponibles)` y, si ese valor es cero, se repone hasta el umbral. El umbral se puede editar desde la propia tabla y se valida que sea mayor o igual a cero.

Endpoints:

| Método | Ruta | Descripción |
|---|---|---|
| `GET` | `/api/admin/inventario/alertas` | Lista de medicamentos bajo umbral |
| `PUT` | `/api/admin/medicamentos/{id}/umbral` | Actualiza el umbral mínimo |

### Facturación de hospitalizaciones

La ficha clínica del veterinario muestra la **cuenta parcial** de la mascota (días de estadía, tarifa diaria, tratamientos sin facturar y total). El botón **"Dar de alta y facturar"** pide confirmación con el resumen, cierra la hospitalización y emite la factura de forma transaccional. El portal del cliente y la ficha del veterinario muestran el historial de facturas con descarga en PDF.

Reglas de cálculo (todos los importes son `Long` en pesos colombianos enteros):

- Días de estadía = `ChronoUnit.DAYS.between(fechaIngreso, fechaAlta)`, con mínimo de **1 día**.
- `subtotalEstadia = días × tarifaDiaria`.
- `subtotalTratamientos = suma del precioUnitario de los tratamientos aún no facturados`.
- `total = subtotalEstadia + subtotalTratamientos`.

La tarifa diaria se configura en **Admin → Configuración** (`http://localhost:4200/admin/configuracion`) o con `PUT /api/admin/configuracion/tarifa`, body `{ "tarifaDiaria": 80000 }`. El valor queda **copiado** en cada factura: cambiar la tarifa o el precio de un medicamento después del alta no modifica las facturas ya emitidas.

Endpoints:

| Método | Ruta | Descripción |
|---|---|---|
| `GET` | `/api/mascotas/{id}/cuenta` | Cuenta parcial, sin persistir |
| `POST` | `/api/mascotas/{id}/alta` | Alta y emisión de factura |
| `GET` | `/api/mascotas/{id}/facturas` | Lista de facturas de la mascota |
| `GET` | `/api/facturas/{id}` | Detalle de la factura |
| `GET` | `/api/facturas/{id}/pdf` | Descarga del PDF (`application/pdf`) |
| `GET` | `/api/admin/configuracion/tarifa` | Consulta de la tarifa vigente |
| `PUT` | `/api/admin/configuracion/tarifa` | Actualización de la tarifa |

> **Limitación conocida:** desactivar una mascota desde el botón genérico de estado de la ficha clínica (AC24) **no** genera factura. El cobro solo ocurre con el flujo "Dar de alta y facturar". Los tratamientos sin facturar de esa mascota se cobrarán en el siguiente alta.

La generación del PDF usa OpenPDF con el logo institucional incluido en `src/main/resources/static/images/`.

### Cuenta de cobro y pago simulado (sin costo)

Al dar de alta, la factura queda en estado `PENDIENTE` y se publica `MascotaDadaDeAltaEvent`. Un listener envía al correo del dueño la cuenta de cobro con un enlace a `/cliente/cuentas/{facturaId}` y registra `ENVIADA`. El envío está envuelto en `try/catch`: si SMTP falla, la factura ya existe y el veterinario/admin puede reenviarla. El link exige login; el backend valida la propiedad de la mascota en cada endpoint.

El pago es **100 % simulado**: no hay pasarela externa, credenciales, webhooks, comisiones ni movimientos de dinero. El botón del portal llama al backend, que valida propiedad/estado/total, guarda `PAGADA`, `fechaPago`, `referenciaPago` y `valorPagado`, y publica `PagoConfirmadoEvent`. Repetir el pago devuelve el mismo comprobante. El comprobante PDF se descarga desde `/api/cliente/cuentas/{id}/comprobante` y el correo de confirmación usa la misma referencia.

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| `GET` | `/api/cliente/cuentas` | `DUENO` | Cuentas de cobro del cliente autenticado |
| `GET` | `/api/cliente/cuentas/{id}` | `DUENO` | Detalle validando propiedad de la mascota |
| `POST` | `/api/cliente/cuentas/{id}/pagar` | `DUENO` | Confirma el pago simulado (idempotente) |
| `GET` | `/api/cliente/cuentas/{id}/comprobante` | `DUENO` | Descarga el comprobante PDF |
| `POST` | `/api/veterinario/facturas/{id}/reenviar-cuenta` | `VETERINARIO` | Reenvía la cuenta por correo |
| `POST` | `/api/admin/facturas/{id}/reenviar-cuenta` | `ADMIN` | Reenvía la cuenta por correo |
| `GET` | `/api/admin/cobros/resumen` | `ADMIN` | Pendientes, enviadas, pagadas y total por cobrar |
| `GET` | `/api/reportes/cobros?mes=&anio=&formato=pdf\|xlsx` | `ADMIN` | Reporte mensual de cobros |

El correo usa `app.frontend.url` (configurable con `FRONTEND_URL`). Para desarrollo con Mailtrap, configura `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME` y `MAIL_PASSWORD`; con `CORREO_ENABLED=false` la facturación sigue funcionando sin SMTP.

## Reportes PDF y Excel (Fase 4)

Los reportes se construyen en un modelo neutral (`ReporteTabular`) y se renderizan con una fábrica de estrategias: `PdfGeneradorReporte` (OpenPDF) o `ExcelGeneradorReporte` (Apache POI). Ningún endpoint devuelve entidades JPA y todos los importes siguen siendo `Long` en COP.

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| `GET` | `/api/reportes/mascotas/{id}/historial?formato=pdf\|xlsx` | Personal o dueño de la mascota | Historial médico de la mascota |
| `GET` | `/api/reportes/ventas?mes=&anio=&formato=pdf\|xlsx` | `ADMIN` | Ventas y ganancias del mes; por omisión, el mes actual de `America/Bogota` |
| `GET` | `/api/reportes/inventario?formato=pdf\|xlsx` | `ADMIN` | Inventario actual, con bajo umbral primero y resaltado |

El parámetro `formato` admite `pdf`, `xlsx` y `excel` (sin distinción de mayúsculas); por omisión es `pdf`. Las respuestas incluyen `Content-Disposition: attachment` con nombre sanitizado y `Cache-Control: no-store`. Si el reporte supera `app.reportes.max-filas` (10 000 por defecto), el servicio devuelve `422` con un mensaje para reducir el rango.

La interfaz reutiliza `descargarArchivo` y agrega el componente `app-boton-exportar` en la ficha clínica del veterinario y en el detalle de mascota del cliente. El dashboard administrativo incluye `app-panel-reportes` con selector de mes/año para ventas y descarga de inventario. Los errores llegan como `Blob` y se convierten a mensaje legible antes de mostrarse.

> **Limitación conocida:** la ganancia de ventas usa el `precioCompra` **actual** de la droga, porque el tratamiento solo congela `precioVenta`. Si el costo de compra cambia después de aplicar un tratamiento, la ganancia histórica del reporte puede diferir de la real de ese momento. Dashboard y reporte comparten `EstadisticasVentasService`, por lo que ambos muestran el mismo valor.

### Checklist manual del cobro simulado

1. Login veterinario → ficha clínica → **Dar de alta y facturar**.
2. Revisar el correo (Mailtrap en desarrollo) con el enlace `Mis cuentas`.
3. Login cliente → **Cuentas** → detalle de la factura.
4. **Pagar** → confirmar → ver referencia y descargar comprobante.
5. Volver a la ficha clínica: el badge debe decir **Pagada**.
6. Reintentar el pago: debe devolver la misma referencia y no duplicar cargos.
7. Intentar abrir la cuenta de otro dueño: el backend debe bloquearlo.
8. Admin → Reportes → **Cobros** con los filtros Mes/Año.


## Notificaciones por correo (Fase 3)

El negocio publica eventos `AFTER_COMMIT` (`MascotaRegistradaEvent`, `TratamientoAplicadoEvent`, `MascotaDadaDeAltaEvent`). El envío real ocurre en el ejecutor asíncrono `emailExecutor` y nunca dentro de la transacción que crea la mascota, aplica el tratamiento o emite la factura. Si SMTP falla, la operación de negocio se confirma y el incidente queda en la bitácora.

| Evento | Momento | Correo |
|---|---|---|
| `MascotaRegistradaEvent` | Alta de una mascota | Confirmación de ingreso con datos clínicos |
| `TratamientoAplicadoEvent` | Tratamiento aplicado | Resumen de los tratamientos del día |
| `MascotaDadaDeAltaEvent` | Alta y facturación | Aviso de recogida con días y total |

**Límite diario:** como máximo un correo de tratamiento por mascota y día (`America/Bogota`). **Reintentos:** un `FALLIDO` se reintenta cada `app.mail.reintento-cada-ms` hasta `app.mail.max-intentos`; el admin también puede reintentar manualmente desde **Admin → Notificaciones**. **Sin correo válido:** se registra `OMITIDO` sin lanzar excepción. La bitácora guarda `mascotaId`/`mascotaNombre` como referencia lógica sin FK para sobrevivir borrados en cascada.

Endpoints de administración:

| Método | Ruta | Descripción |
|---|---|---|
| `GET` | `/api/admin/notificaciones?page=0&size=20&estado=&tipo=` | Bitácora paginada, más reciente primero (`size` ≤ 100) |
| `POST` | `/api/admin/notificaciones/{id}/reintentar` | Reintento manual (`202` con el DTO actualizado) |

Fuentes de los diagramas: `docs/diagrams/script-class-diagram.txt`, `docs/diagrams/script-entidad-relacion.mmd` y `docs/diagrams/flujo-reportes.mmd`. Mapa de navegación y mockups: `docs/mapa-navegacion.md`.

## Backend (Spring Boot)

### Descripción

Aplicación servidor con separación clara de responsabilidades mediante el patrón de capas:

```
Controller  ->  Service  ->  Repository
(@Controller)   (@Service)   (@Repository, HashMap en memoria)
```

Cada capa se comunica únicamente con la capa inferior y las dependencias se gestionan con inyección por `@Autowired`, de modo que Spring crea e inyecta automáticamente las instancias de cada clase.

### Estructura del backend

```
├── pom.xml                                  # Configuración Maven (Spring Boot 3.5.4, Lombok, Thymeleaf)
└── src/main/
    ├── java/com/vetopia/
    │   ├── VetopiaApplication.java          # Clase principal (@SpringBootApplication)
    │   ├── controller/
    │   │   ├── HomeController.java          # Raíz "/" y login "/login"
    │   │   ├── VeterinarioMascotaController.java  # @Controller + @RequestMapping("/veterinario/mascotas")
    │   │   └── ClienteMascotaController.java      # @Controller + @RequestMapping("/cliente/mascotas")
    │   ├── service/
    │   │   ├── MascotaService.java          # Interfaz de lógica de negocio
    │   │   └── MascotaServiceImpl.java      # @Service (inyecta el repositorio con @Autowired)
    │   ├── repository/
    │   │   ├── MascotaRepository.java       # Interfaz DAO
    │   │   └── MascotaRepositoryImpl.java   # @Repository con HashMap (persistencia simulada)
    │   └── entities/
    │       └── Mascota.java                 # Entidad con Lombok (@Data, @NoArgsConstructor, @AllArgsConstructor)
    └── resources/
        ├── application.properties
        ├── templates/                       # Vistas Thymeleaf
        │   ├── principal-cliente.html       # Listado de mascotas (portal del cliente)
        │   ├── fragmentos-portal.html       # Fragments head/footer del portal
        │   ├── fragmentos-landing.html      # Fragments head/footer de la landing
        │   ├── landing/index.html           # Landing institucional
        │   ├── login/login.html             # Página de inicio de sesión
        │   ├── cliente/
        │   │   └── detalle-mascota.html     # Detalle de una mascota (portal del cliente)
        │   └── veterinario/                 # Vistas del portal del veterinario
        │       ├── mascotas-cargo.html      # Listado de mascotas a cargo
        │       ├── ficha-clinica.html       # Ficha clínica de una mascota
        │       ├── registrar-cliente.html   # Formulario de registro de cliente
        │       ├── registrar-mascotas.html  # Formulario de registro de mascota
        │       ├── asignar-tratamiento.html # Formulario de asignación de tratamiento
        │       └── tratamiento-confirmacion.html # Confirmación de tratamiento
        └── static/
            ├── css/styles.css               # Estilos personalizados del landing
            ├── js/main.js                   # Efecto glass del header al hacer scroll
            └── images/                      # Logo y recursos visuales
```

### Requisitos

- JDK 21 o superior
- Maven 3.9+

### Cómo ejecutar el backend

```bash
mvn spring-boot:run
```

Luego abre en el navegador:

| Ruta | Descripción |
|---|---|
| `http://localhost:8090/` | Landing institucional |
| `http://localhost:8090/login` | Inicio de sesión |
| `http://localhost:8090/veterinario/mascotas` | Portal del veterinario: listado de mascotas a cargo |
| `http://localhost:8090/veterinario/mascotas/ficha?id=1` | Ficha clínica de la mascota con id 1 |
| `http://localhost:8090/cliente/mascotas` | Portal del cliente: listado de mascotas |
| `http://localhost:8090/cliente/mascotas/detalle?id=1` | Detalle de la mascota con id 1 |
| `http://localhost:8090/swagger-ui.html` | Swagger UI con los endpoints REST |
| `http://localhost:8090/v3/api-docs` | Especificación OpenAPI en JSON |

### Funcionalidades

- **Listado de mascotas** ordenadas alfabéticamente (regla de negocio en el Service).
- **Detalle de mascota** con validación del identificador y panel amigable cuando no existe.
- **Persistencia simulada** en memoria (`HashMap`) precargada con datos de ejemplo; al conectar una base de datos real solo cambia la implementación del repositorio.

### Tecnologías del backend

- Java 21
- Spring Boot 3.5.4 (Web + Thymeleaf)
- Lombok
- Tailwind CSS (vía CDN) con paleta Material Design M3 personalizada
- Google Fonts: Hanken Grotesk, Bricolage Grotesque, JetBrains Mono y Material Symbols Outlined

## Frontend (Angular)

Proyecto generado con [Angular CLI](https://github.com/angular/angular-cli) versión 19.2.27, con Vite y Tailwind CSS 4.

### Estructura del frontend

```
├── angular.json                             # Configuración del workspace Angular
├── package.json / package-lock.json         # Dependencias npm
├── tsconfig.json / tsconfig.app.json / tsconfig.spec.json
├── vite.config.ts                           # Configuración Vite + plugin Tailwind
├── tailwind.config.js                       # Tema Tailwind (paleta Vetopia)
├── postcss.config.json
├── src/
│   ├── app/
│   │   ├── models/                          # Modelos de dominio (Mascota, Duño, Veterinario, Administrador, FichaClinica, Tratamiento, Droga) + enums
│   │   ├── pages/                           # landing, mascotas, ficha-clinica, registrar-mascota, editar-mascota
│   │   ├── service/                         # mascota.service.ts
│   │   ├── utils/                           # header, footer
│   │   ├── app.component.ts                 # Componente raíz
│   │   ├── app.config.ts
│   │   └── app.routes.ts                    # Rutas de la aplicación
│   ├── index.html
│   ├── main.ts
│   └── styles.css
└── public/                                  # favicon e imágenes
```

### Requisitos

- Node.js y npm (versión compatible con Angular 19)

### Cómo ejecutar el frontend

```bash
ng serve
```

Una vez en marcha, abre `http://localhost:4200/`. La aplicación recarga automáticamente al modificar los fuentes.

### Generar componentes

```bash
ng generate component component-name
```

Para una lista completa de esquemas (componentes, directivas, pipes), ejecuta:

```bash
ng generate --help
```

### Build

```bash
ng build
```

Compila el proyecto y almacena los artefactos en el directorio `dist/`. Por defecto, el build de producción optimiza la aplicación para rendimiento y velocidad.

### Tests unitarios

```bash
ng test
```

Ejecuta los tests unitarios con [Karma](https://karma-runner.github.io).

### Recursos adicionales

Para más información sobre Angular CLI, incluyendo referencias de comandos, visita la [Angular CLI Overview and Command Reference](https://angular.dev/tools/cli).
