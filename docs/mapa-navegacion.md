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

> Los errores de acceso se muestran en un aviso rojo dentro de la misma tarjeta; el archivo se descarga con `Content-Disposition` del servidor.

## Mockup — detalle de mascota (cliente)

```text
+--------------------------------------------------------------+
| Portal Cliente      Mascotas   Citas              Cerrar sesión|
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
+--------------------------------------------------------------+
|  Tratamientos por medicamento | Top tratamientos              |
+--------------------------------------------------------------+
```

## Notas de integración posterior

- La Fase 3 (correo) se entregó en `feature/notificaciones-email`; al integrarla, el `Clock` de reportes (`relojReportes`) convive con `relojAplicacion` sin ambigüedad.
- Tras fusionar ambas ramas, repetir `mvn clean test` con `SPRING_PROFILES_ACTIVE=test` y `npm run build`; las pruebas E2E siguen excluidas.
