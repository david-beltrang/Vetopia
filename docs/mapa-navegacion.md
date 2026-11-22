# Mapa de navegación y mockups

Este documento describe los puntos de entrada de la interfaz Angular y dónde se encuentran los controles de exportación añadidos en la Fase 4. Las rutas son las del frontend (`http://localhost:4200`); el backend responde en `http://localhost:8090`.

## Mapa general

```text
/ (landing)
├── /login ───────────────────────────────────────────────┐
├── /cliente/mascotas?duenoId=…                           │
│   └── /cliente/mascotas/detalle?id=…&duenoId=…          │  rol CLIENTE
│       ├── app-datos-mascota-cliente                     │
│       ├── app-historial-mascota                         │
│       ├── app-boton-exportar (PDF / Excel)  ← NUEVO     │
│       └── app-facturas-mascota                          │
│   └── /cliente/cuentas                                  │  rol CLIENTE
│       ├── /cliente/cuentas/:facturaId                   │
│       └── /cliente/pagos/:facturaId                      │  confirmación de pago
├── /veterinario/mascotas?veterinarioId=…                 │  rol VETERINARIO
│   └── /veterinario/mascotas/ficha?id=…&veterinarioId=…  │
│       ├── app-estado-paciente / app-datos-mascota       │
│       ├── app-historial-medico                          │
│       ├── app-boton-exportar (PDF / Excel)  ← NUEVO     │
│       ├── app-cuenta-mascota (alta y factura)           │
│       └── app-facturas-mascota                          │
└── /admin/dashboard?adminId=…  ← app-panel-reportes      │  rol ADMIN
    ├── app-kpi-grid                                      │
    ├── app-alertas-inventario                            │
    ├── app-panel-reportes (Ventas + Inventario) ← NUEVO  │
    ├── app-tratamientos-por-medicamento                  │
    └── app-top-tratamientos                              │
        └── /admin/configuracion (tarifa diaria) ─────────┘
```

## Puntos de exportación (Fase 4)

| Pantalla | Componente | Endpoint | Control de acceso |
|---|---|---|---|
| Detalle de mascota (cliente) | `app-boton-exportar` | `GET /api/reportes/mascotas/{id}/historial` | El backend exige que el JWT pertenezca al dueño |
| Ficha clínica (veterinario) | `app-boton-exportar` | `GET /api/reportes/mascotas/{id}/historial` | Cualquier personal autenticado |
| Dashboard (admin) | `app-panel-reportes` → ventas | `GET /api/reportes/ventas?mes=&anio=` | Solo `ADMIN` |
| Dashboard (admin) | `app-panel-reportes` → inventario | `GET /api/reportes/inventario` | Solo `ADMIN` |
| Dashboard (admin) | `app-panel-reportes` → cobros | `GET /api/reportes/cobros?mes=&anio=` | Solo `ADMIN` |
| Mis cuentas (cliente) | `ListarCuentasClienteComponent` | `GET /api/cliente/cuentas` | El backend filtra por dueño del JWT |
| Detalle de cuenta (cliente) | `DetalleCuentaClienteComponent` | `GET /api/cliente/cuentas/{id}` | El backend valida propiedad de la mascota |
| Pasarela de pago | `PagoSimuladoComponent` | `POST /api/cliente/cuentas/{id}/pagar` | Idempotente |

> Los errores de acceso se muestran en un aviso rojo dentro de la misma tarjeta; el archivo se descarga con `Content-Disposition` del servidor.

## Mockup — detalle de mascota (cliente)

```text
+--------------------------------------------------------------+
| Portal Cliente   Mascotas   Citas   Cuentas       Cerrar sesión|
+--------------------------------------------------------------+
|  [Foto]  Firulais · Perro · 5 años                            |
|  Datos de la mascota ...                                      |
+--------------------------------------------------------------+
|  Historial de tratamientos                                   |
|  22/11/2026  Vacuna antirrábica   Dr. Pérez                   |
+--------------------------------------------------------------+
|  Historial de la mascota:  [ PDF ]  [ Excel ]   ← NUEVO        |
+--------------------------------------------------------------+
|  Facturas: Nro. 12 · 22/11/2026 · $120.000 · [Descargar]      |
|  Cuentas: Nro. 12 · Pendiente · [Ver cuenta]                  |
+--------------------------------------------------------------+
```

## Mockup — ficha clínica (veterinario)

```text
+--------------------------------------------------------------+
| Portal Veterinario   Mascotas   Clientes        Cerrar sesión |
+--------------------------------------------------------------+
|  Estado: Activo     Datos mascota     Datos propietario        |
+--------------------------------------------------------------+
|  Historial médico cronológico                                 |
+--------------------------------------------------------------+
|  Historial clínico: [ PDF ] [ Excel ]          ← NUEVO         |
+--------------------------------------------------------------+
|  Cuenta: 3 días · $150.000/día · Tratamientos $90.000          |
|  [ Dar de alta y facturar ]                                    |
+--------------------------------------------------------------+
|  Facturas emitidas ...                                         |
+--------------------------------------------------------------+
```

## Mockup — dashboard (administrador)

```text
+--------------------------------------------------------------+
| Portal Admin   Dashboard   Inventario   Configuración          |
+--------------------------------------------------------------+
|  KPI 1        KPI 2        KPI 3        KPI 4                  |
+--------------------------------------------------------------+
|  Alertas de inventario (umbral editable)                       |
+--------------------------------------------------------------+
|  REPORTES                                         ← NUEVO      |
|  +---------------------------+ +---------------------------+   |
|  | Ventas por medicamento    | | Inventario actual         |   |
|  | Mes [Noviembre v] Año [v] | | Bajo umbral primero        |   |
|  | Ventas: [PDF] [Excel]     | | Inventario: [PDF] [Excel]  |   |
|  +---------------------------+ +---------------------------+   |
|  | Cobros: pendientes/enviadas/pagadas · [PDF] [Excel]    |   |
|  +--------------------------------------------------------+   |
+--------------------------------------------------------------+
|  Tratamientos por medicamento | Top tratamientos              |
+--------------------------------------------------------------+
```

## Fase 3 — Notificaciones

Ruta nueva `/admin/notificaciones`, accesible desde **Admin → Notificaciones** en la barra superior. Muestra la bitácora de correos filtrable por estado/tipo, paginada, con reintento manual en filas `FALLIDO`. Los envíos son asíncronos: un fallo SMTP no revierte la operación de negocio y queda registrado en la bitácora.

## Notas de integración posterior

- El correo de cuenta de cobro ya está integrado en esta rama mediante `CuentaCobroMailListener`; usa `app.frontend.url` y no depende de `feature/notificaciones-email`.
- Tras fusionar ambas ramas, repetir `mvn clean test` con `SPRING_PROFILES_ACTIVE=test` y `npm run build`; las pruebas E2E siguen excluidas.
