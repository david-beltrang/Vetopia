# Cambios adicionales (Fases 0, 1, 2 y 4)

Resumen de lo implementado sobre los planes `implementation_plan_fase1.md` e `implementation_plan_fases_3_4.md`. La Fase 3 (correo) se entregó en la rama `feature/notificaciones-email` (commit `9510a9b`); la Fase 4 (reportes) se entrega en `feature/reportes`. **No se ha hecho merge entre ambas ramas**: cada rama parte de `feature/funcionalidades` y debe integrarse antes de producción.

## Fase 0 — Preparación

- CORS global registrado y errores REST uniformes con `{ timestamp, status, error, message, path }`.
- Usuarios y roles de prueba cargados en el perfil `test`.
- Importes monetarios unificados como `Long` (pesos colombianos enteros), sin `BigDecimal`.
- `Tratamiento.precioUnitario`, `Mascota.fechaIngreso` y `Mascota.fechaAlta` integrados en el modelo.
- Diagramas de clases y entidad-relación actualizados.

## Fase 1 — Alertas de inventario

- `Droga.umbralMinimo` (por defecto 10, `@Min(0)`) y umbrales en los cargadores de datos.
- Consulta de drogas bajo umbral y conteo agrupado de consumo de los últimos 30 días.
- `AlertaInventarioDTO`, `ActualizarUmbralDTO`, `InventarioService` y `InventarioRestController`.
- Tarjeta `alertas-inventario` en el dashboard administrativo, con edición validada del umbral.
- Endpoints: `GET /api/admin/inventario/alertas`, `PUT /api/admin/medicamentos/{id}/umbral`.
- Corrección posterior: las URLs del servicio Angular se ajustaron para incluir el prefijo `/api`.

## Fase 2 — Facturación y cobro de estadía

- `ConfiguracionClinica` (fila única, tarifa diaria inicial de 80.000 COP) y `Factura` con importes copiados al emitir.
- `Tratamiento.factura` (`@ManyToOne` anulable) para distinguir tratamientos facturados de pendientes.
- Evento `MascotaDadaDeAltaEvent` publicado al dar de alta; la suscripción de correo vive en la Fase 3.
- Repositorios, DTOs, `FacturacionService`, `ConfiguracionService` y cálculo compartido sin duplicación.
- Generación de PDF con OpenPDF y el logo local de Vetopia (`FacturaPdfGenerator`).
- Componentes Angular: cuenta y alta facturada en la ficha clínica, historial de facturas reutilizable en portales del veterinario y del cliente, y pantalla de configuración de tarifa para el administrador.
- Utilidad compartida `descargarArchivo` para Blob, reutilizada en la Fase 4.
- Endpoints: los documentados en la sección "Alertas de inventario y facturación" del `README.md`.
- Diagramas de clases y entidad-relación actualizados con `Factura`, `ConfiguracionClinica`, `factura_id` y `umbralMinimo`.

## Fase 4 — Reportes PDF y Excel

- Modelo neutral `ReporteTabular` (`FormatoReporte`, `TipoColumna`, `ColumnaReporte`, `Dato`, `SeccionReporte`, `ArchivoGenerado`) sin exponer entidades JPA.
- Estrategia `GeneradorReporte` + `GeneradorReporteFactory`, con implementaciones OpenPDF y Apache POI; `FacturaPdfGenerator` reutiliza `PdfComponentes`, `FormatoMoneda`, `EstiloReporte` y `NombreArchivo` sin cambiar su salida visible.
- Builders `HistorialMascotaReporteBuilder`, `VentasReporteBuilder` e `InventarioReporteBuilder`; `ReporteService` centraliza acceso, reloj (`relojReportes`) y límite de filas.
- `EstadisticasVentasService` compartido entre dashboard y reporte, con `AccesoMascotaService` y `AccesoAdministradorService` para propiedad/roles.
- `ReporteRestController` en `com.vetopia.rest` (para que `RestExceptionHandler` devuelva JSON), cabeceras `Content-Disposition` y `Cache-Control: no-store`, Bean Validation y documentación Swagger.
- Seguridad: historial para personal/dueño; ventas e inventario solo `ADMIN`. CORS expone `Content-Disposition`.
- Configuración `app.zona-horaria=America/Bogota`, `app.reportes.max-filas=10000` y datos institucionales `app.clinica.*` (variables de entorno opcionales).
- Frontend: `ReportesService`, `extraerNombreArchivo`, conversión de errores `Blob`, componente `app-boton-exportar` en ficha clínica y detalle de mascota, y `app-panel-reportes` en el dashboard.
- Pruebas T4.1–T4.14: 14 pruebas nuevas con datos creados y eliminados por la propia prueba (`@Transactional`). Batería completa: **65 pruebas, 0 fallos, 0 errores** con el perfil `test`.
- Diagramas: `script-class-diagram.txt` y `script-entidad-relacion.mmd` actualizados; nuevo `flujo-reportes.mmd`. Mapa y mockups en `docs/mapa-navegacion.md`.

## Decisiones que se apartan del plan

- **Dinero como `Long`, no `BigDecimal`**: decisión explícita del usuario. Todos los importes, la tarifa y las celdas monetarias son enteros COP.
- **Entidad `Droga`, no `Medicamento`**: el proyecto ya modelaba los medicamentos como `Droga`; se conservó ese nombre.
- **Ramas por fase desde `feature/funcionalidades`**: el plan pedía `desarrollo`, que no existe en el repositorio. Fase 3 en `feature/notificaciones-email`; Fase 4 en `feature/reportes`. No se tocó `produccion`, `master` ni `develop`.
- **Sin `fallbackExecution=true` en Fase 3**: el correo se publica con `AFTER_COMMIT` y `@Async("emailExecutor")`.
- **`NotificacionEmail` sin FK a mascota**: se conservan `mascotaId` y `mascotaNombre` como referencia lógica plana (AC19).
- **Límite de filas con excepción propia**: se usa `ReporteDemasiadoGrandeException` mapeada a `422` en lugar de `ReglaNegocioException` (400).
- **Controlador de reportes en `com.vetopia.rest`**: `RestExceptionHandler` está acotado a ese paquete, así que los errores de reporte también son JSON uniforme.
- **Dos beans `Clock` calificados**: `relojAplicacion` (Fase 3) y `relojReportes` (Fase 4) evitan ambigüedad al integrar ambas ramas.
- **E2E excluidos**: las pruebas Selenium no forman parte de la ejecución por defecto (no se ejecutaron ni se modificaron).

## TODOs pendientes

- [x] **Fase 4:** generar reportes generales de ventas/inventario en Excel/PDF (reutilizar `descargarArchivo`).
- [x] **Fase 3:** suscribirse a `MascotaDadaDeAltaEvent` y enviar la factura por correo al dueño (en su rama, pendiente de integrar aquí).
- [ ] **Integración de ramas:** combinar `feature/notificaciones-email` y `feature/reportes` sobre `feature/funcionalidades` y ejecutar de nuevo la batería completa.
- [ ] **Feature 13:** sustituir los `TODO(Feature 13): restringir a ROL_*` por anotaciones de seguridad definitivas en los controladores de inventario y facturación.
- [ ] **AC24:** evaluar si el endpoint genérico de activar/desactivar debe emitir factura; hoy solo lo hace el alta (limitación documentada en el README).
- [ ] Reducir el tamaño del bundle inicial de Angular por debajo del presupuesto de 500 kB (advertencia de `ng build`).
- [ ] Regenerar `class-diagram.svg` y `entidad-relacion.svg` con Mermaid CLI cuando esté disponible; las fuentes `.txt`/`.mmd` ya están actualizadas.
- [ ] Ejecutar las pruebas E2E de Selenium con Angular y Chrome en pie cuando se solicite su inclusión.
