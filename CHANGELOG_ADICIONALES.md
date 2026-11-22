# Cambios adicionales (Fases 0, 1 y 2)

Resumen de lo implementado sobre el plan `implementation_plan_fase1.md`. No se implementaron la Fase 3 (envío de correos) ni la Fase 4 (reportes).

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
- Evento `MascotaDadaDeAltaEvent` publicado al dar de alta; sin listener de correo (Fase 3).
- Repositorios, DTOs, `FacturacionService`, `ConfiguracionService` y cálculo compartido sin duplicación.
- Generación de PDF con OpenPDF y el logo local de Vetopia (`FacturaPdfGenerator`).
- Componentes Angular: cuenta y alta facturada en la ficha clínica, historial de facturas reutilizable en portales del veterinario y del cliente, y pantalla de configuración de tarifa para el administrador.
- Utilidad compartida `descargarArchivo` para Blob, reutilizable en la Fase 4.
- Endpoints: los documentados en la sección "Alertas de inventario y facturación" del `README.md`.
- Diagramas de clases y entidad-relación actualizados con `Factura`, `ConfiguracionClinica`, `factura_id` y `umbralMinimo`.

## Decisiones que se apartan del plan

- **Dinero como `Long`, no `BigDecimal`**: decisión explícita del usuario. Todos los importes y la tarifa son enteros COP; el PDF usa formato de miles colombiano.
- **Entidad `Droga`, no `Medicamento`**: el proyecto ya modelaba los medicamentos como `Droga`; se conservó ese nombre y se le agregó el umbral.
- **Una sola rama**: todo el trabajo quedó en `feature/funcionalidades`, sin crear una rama por fase. No se tocó `produccion` ni `master`.
- **Rutas de administración bajo `/api/admin`**: se añadió esta regla a `SecurityConfig` con JWT y autoridad `ADMIN`, y se dejó el `TODO(Feature 13)` indicado por el plan.
- **E2E excluidos**: las pruebas Selenium no forman parte de la ejecución por defecto (no se ejecutaron ni se modificaron).

## TODOs pendientes

- [ ] **Feature 13:** sustituir los `TODO(Feature 13): restringir a ROL_*` por anotaciones de seguridad definitivas en los controladores de inventario y facturación.
- [ ] **Fase 3:** suscribirse a `MascotaDadaDeAltaEvent` y enviar la factura por correo al dueño.
- [ ] **Fase 4:** generar reportes generales de ventas/inventario en Excel/PDF (reutilizar `descargarArchivo`).
- [ ] **AC24:** evaluar si el endpoint genérico de activar/desactivar debe emitir factura; hoy solo lo hace el alta (limitación documentada en el README).
- [ ] Reducir el tamaño del bundle inicial de Angular por debajo del presupuesto de 500 kB (advertencia de `ng build`).
- [ ] Ejecutar las pruebas E2E de Selenium con Angular y Chrome en pie cuando se solicite su inclusión.
