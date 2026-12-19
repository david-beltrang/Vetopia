# Prompt para Claude — Pitchdeck Vetopia

## 1. Tu rol

Eres un diseñador de presentaciones minimalistas. Vas a completar **mi plantilla de slides** con el contenido de **Vetopia**, un hospital veterinario digital.

Trabaja **sobre la plantilla que te adjunto**. Conserva tal cual:

- El logo, los iconos y cualquier elemento del proyecto que ya aparezca.
- La proporción de la diapositiva, los márgenes, la retícula y las posiciones.
- La jerarquía visual existente.

Solo reemplaza los textos de ejemplo por el contenido que te indico abajo y añade los espacios de video donde se te pide. Si la plantilla tiene menos slides de los que propongo, prioriza los marcados como **NÚCLEO**. Si tiene más, reparte el contenido sin inventar slides nuevos.

---

## 2. Reglas de oro

1. **Minimalismo extremo.** Una idea por slide. Nada de párrafos, nada de tablas, nada de bullets dentro del slide.
2. **El detalle técnico va en las notas del presentador**, nunca en el slide visible. Yo te doy el detalle completo para que escribas unas notas correctas, pero el slide debe respirar.
3. **Máximo 4 palabras por título.** Mayúsculas permitidas si la plantilla ya las usa. Sin adjetivos decorativos.
4. **Una sola línea de contexto** como máximo, de 10 palabras o menos. Si el título ya lo dice todo, omítela.
5. **Cero texto dentro del placeholder de video.** El recuadro se deja vacío; yo pondré mi grabación.
6. **No inventes cifras, nombres, correos ni datos de prueba.** Usa solo lo que está en este prompt.
7. **No uses estas palabras en ningún slide visible:** `simulado`, `simulada`, `demo`, `mock`, `fake`, `pasarela`, `webhook`, `comisión`, `gratis`, `sin costo`, `test`, `prueba`. Tampoco los nombres internos `ProveedorPagoSimulado`, `pagarSimulado`, `PagoSimuladoComponent` ni referencias `SIM-...`.
8. Las palabras prohibidas del punto 7 **sí pueden aparecer en las notas del presentador** para explicarme el funcionamiento, pero nunca en el texto de la diapositiva.

---

## 3. Contexto del proyecto (para escribir con propiedad)

### 3.1 Esencia

**Vetopia — Hospital Veterinario del Futuro.**

Aplicación web full-stack que digitaliza la operación completa de una clínica veterinaria: desde la landing pública hasta el cobro y los reportes administrativos.

Frase de marca de la landing, tal cual:

> **PRECISIÓN EN EL CUIDADO ANIMAL**

Idea fuerza para el pitch: *toda la operación de un hospital veterinario conectada en una sola plataforma, con el dueño, el veterinario y el administrador viendo exactamente lo que les corresponde.*

### 3.2 Quiénes lo usan

| Persona | Rol en frontend | Autoridad en backend | Qué ve |
|---|---|---|---|
| Dueño / cliente | `CLIENTE` | `DUENO` | Sus mascotas, citas, historial, cuentas de cobro y pagos |
| Veterinario | `VETERINARIO` | `VETERINARIO` | Mascotas a cargo, ficha clínica, tratamientos, facturación y reenvío de cuentas |
| Administrador | `ADMINISTRADOR` | `ADMIN` | Configuración, dashboard, reportes y resumen de cobros |

La correspondencia `CLIENTE ↔ DUENO` y `ADMINISTRADOR ↔ ADMIN` es intencional: el frontend usa un nombre y el JWT otro. Es el mismo usuario.

### 3.3 Arquitectura y stack

**Backend** — Spring Boot 3.5.4, Java 17, Maven.

- Arquitectura por capas: `Controller REST → Service (interfaz + Impl, @Transactional) → Repository JPA → Entity → H2`.
- Spring Security + JWT con firma **HS512**. El token se guarda en `localStorage` como `token`, `rol` y `userId`.
- `authInterceptor` en Angular añade `Authorization: Bearer <JWT>` a cada petición. Si llega un 401, limpia la sesión y vuelve al login.
- Base de datos H2 en memoria en todos los perfiles (`jdbc:h2:mem:vetopia`). `ddl-auto=create-drop`, así que los datos se siembran en cada arranque y no hay archivos bloqueados entre ejecuciones.
- Springdoc OpenAPI + Swagger UI en `/swagger-ui.html`.
- Correo con Spring Mail. Integración opcional con **OpenRouter** para sugerir la especialidad de una cita; si no hay clave o falla, la interfaz pide elegirla manualmente.
- PDF con **OpenPDF 2.0.4**. Excel con **Apache POI 5.2.3**.
- Actuator, JUnit 5, Mockito, MockMvc y Selenium.

**Frontend** — Angular 19 (componentes standalone), TypeScript 5.7, RxJS 7.8, Angular Router, Tailwind CSS 4, Material Symbols.

- Comunicación por `HttpClient` contra `API_URL = http://localhost:8090`.
- Backend en `http://localhost:8090`, frontend en `http://localhost:4200`.
- Guards por ruta y por rol. Control de flujo `@if` / `@for`, formularios reactivos, `signal()`.
- Las descargas de archivos se hacen como `Blob`: el backend manda `Content-Disposition: attachment` y `Cache-Control: no-store`.

### 3.4 Datos y reglas que hacen única la app

- Se siembran **50 dueños, 100 mascotas, 240 tratamientos repartidos en 60 meses**, 5 veterinarios, 3 administradores, drogas leídas desde `drogasVetopia.xlsx` y **8 medicamentos en alerta de inventario**.
- Las facturas semilla están marcadas como demo y **se excluyen solo del resumen administrativo**; siguen apareciendo en los reportes PDF/Excel.
- Los importes son `Long` en pesos colombianos enteros y se formatean como COP.
- La tarifa diaria se copia dentro de cada factura: cambiarla después **no altera** las facturas ya emitidas.
- El dueño solo puede ver y pagar sus propias mascotas; el backend valida la propiedad en cada endpoint.
- Los correos usan `app.frontend.url` (`FRONTEND_URL`). Si SMTP falla, la facturación y el pago siguen funcionando: el envío está envuelto en `try/catch` y existe reenvío manual.

### 3.5 Vocabulario correcto para los slides

| No escribas | Escribe |
|---|---|
| Pago simulado / simulación de pago | Cuenta de cobro / Confirmación de pago |
| Proveedor simulado | Confirmación interna |
| SIM-... | VT-... |
| Enviada (en el portal del cliente) | **Recibida** |
| Reintento, mockeo, entorno de prueba | Confirmación idempotente |

En el portal del cliente los estados son **Pendiente**, **Recibida** y **Pagada**. El personal/admin conserva “Enviada” internamente.

---

## 4. Sistema visual — usa estos colores exactos

No uses una paleta genérica de “verde salud”. Esta es la paleta real del proyecto, tomada de `tailwind.config.js` y `src/styles.css`.

### 4.1 Tema oscuro (recomendado para el deck)

Es el tema de la landing. Fondo profundo, menta como acento.

| Token | Hex | Uso en el deck |
|---|---|---|
| `background` | `#0F1512` | Fondo principal de los slides |
| `deep-carbon` | `#0B0F10` | Fondo de bloques y del placeholder de video |
| `surface-elevated` | `#1A1F21` | Superficies elevadas, tarjetas, recuadros |
| `primary` | `#E1FFF1` | Texto principal sobre fondo oscuro (menta casi blanco) |
| `mint-accent` | `#81F0CA` | Acento, CTA, subrayados, borde del video |
| `on-surface-variant` | `#BCCAC2` | Texto secundario sobre fondo oscuro |
| `surface-cream` | `#D3D3D3` | Texto apagado / divisores claros |

### 4.2 Tema claro (solo si un slide necesita fondo claro)

Es el tema del portal `.tema-portal`. No lo mezcles con el oscuro en el mismo slide.

| Token | Hex | Uso |
|---|---|---|
| `primary` | `#006C52` | Verde de marca sobre fondo claro |
| `primary-container` | `#7FFFD4` | Rellenos suaves de acento |
| `on-primary` | `#FFFFFF` | Texto sobre `#006C52` |
| `surface` | `#F7F9FB` | Fondo claro |
| `surface-container-lowest` | `#FFFFFF` | Tarjetas |
| `on-surface` | `#191C1E` | Texto principal sobre claro |
| `on-surface-variant` | `#3D4A44` | Texto secundario sobre claro |
| `outline` | `#6D7A73` | Bordes |

### 4.3 Color semántico (uso muy limitado)

| Estado | Hex |
|---|---|
| Éxito / pagado | `#059669`, contenedor `#D1FAE5` |
| Error / alerta | `#BA1A1A` o `#DC2626`, contenedor `#FFDAD6` |

Regla: el rojo solo para la slide de alertas de inventario; el verde de éxito solo para el estado **Pagada**.

### 4.4 Tipografía

| Rol | Fuente | Estilo |
|---|---|---|
| Títulos | **Bricolage Grotesque** | Peso 800, tracking `-0.04em` |
| Cuerpo y frases | **Hanken Grotesk** | Peso 400 / 700 |
| Etiquetas (`VIDEO`, números de slide, rótulos) | **JetBrains Mono** | 12px, mayúsculas, tracking `0.1em` |
| Iconos | **Material Symbols Outlined** | Solo si la plantilla ya los usa |

Escalas disponibles: display `96px`, headline `64px`, subtítulo `32px`, cuerpo `20px / 16px`, etiqueta `12px`. En slides usa como máximo `64px` para el título y `20px` para la línea de contexto.

### 4.5 Espaciado y forma

- Margen lateral generoso: equivalente a `80px` en escritorio; nunca pegues el texto al borde.
- Contenedor máximo `1440px`.
- Separación entre bloques: amplia (equivalente a `160px` entre secciones en la web).
- Radios: `4px` para botones/etiquetas, `12px` para el placeholder de video, `9999px` solo para pills.
- Sin degradados nuevos, sin sombras nuevas, sin bordes decorativos. Si la plantilla ya trae un efecto, consérvalo; no añadas otro.

---

## 5. Anatomía obligatoria de cada slide de flujo

Cada slide que muestre una funcionalidad tendrá **tres zonas, en este orden**:

1. **Título** — creativo, corto y minimalista. 1 a 4 palabras. Es lo único que debe destacar.
2. **Contexto** — una sola frase de máximo 10 palabras que nombre el flujo. Si el título ya lo dice, elimínala. Nunca la conviertas en lista.
3. **Video** — el espacio para la grabación que yo haré de la funcionalidad. Aplica la especificación de la sección 6.

Ejemplo de estructura:

```text
[ ZONA 1 ]
ALTA, SIN FRICCIÓN

[ ZONA 2 ]
Cuenta cerrada, factura emitida.

[ ZONA 3 ]
┌──────────────────────────────┐
│                              │
│          ▶  VIDEO            │
│                              │
└──────────────────────────────┘
```

---

## 6. Especificación del placeholder de video

Este recuadro se repite en **todos** los slides de flujo.

- Proporción **16:9**, centrado, ocupando entre el 65 % y el 80 % del ancho del slide.
- Fondo `#1A1F21` (o `#0B0F10` si la plantilla prefiere el tono más profundo).
- Borde de `1px` en `#81F0CA` al 40 % de opacidad, o punteado si la plantilla ya usa punteados. Radio `12px`.
- Icono central `play_arrow` de Material Symbols en `#81F0CA`, tamaño moderado, sin círculo ni botón.
- Etiqueta abajo a la izquierda: `VIDEO`, en JetBrains Mono 12px, mayúsculas, color `#BCCAC2`.
- **No pongas** capturas de pantalla, barras de progreso falsas, miniaturas, ni texto dentro del recuadro.
- En las notas del presentador escribe: `Aquí va la grabación de: [nombre del flujo]`.

---

## 7. Estructura del deck y contenido por slide

Para cada slide te indico el título sugerido, la línea de contexto, el detalle que debe ir en **notas del presentador** y qué debo grabar en el video. Puedes mejorar el título si encuentras uno más corto, pero no alargues el texto visible.

---

### Slide 0 — Portada

**Título:** `VETOPIA`

**Contexto:** `Precisión en el cuidado animal`

**Notas del presentador:**
Abre la landing institucional. El producto es una plataforma única para la operación de un hospital veterinario: portales para el dueño y el veterinario, panel administrativo, API REST y documentación viva con Swagger. El nombre y el eslogan vienen de la identidad real del proyecto.

**Video:** ninguno. Usa el logo de la plantilla sobre fondo `#0F1512` con acento `#81F0CA`.

---

### Slide 1 — NÚCLEO — Tres portales, una clínica

**Título sugerido:** `UNA SOLA CLÍNICA`

**Contexto:** `Tres portales, una sola verdad.`

**Notas del presentador:**
Angular consume una única API Spring Boot. El dueño ve sus mascotas y cuentas; el veterinario trabaja la ficha clínica y factura; el administrador configura, reporta y supervisa cobros. El backend es la única fuente de verdad: el frontend muestra datos y envía peticiones, pero nunca decide un estado por su cuenta. Login con JWT HS512, roles `DUENO`, `VETERINARIO` y `ADMIN` en el servidor.

**Video:** panorámica rápida de los tres portales (sin grabación nueva si la plantilla ya tiene elementos de cada uno).

---

### Slide 2 — NÚCLEO — Login

**Título sugerido:** `ENTRAR Y LISTO`

**Contexto:** `Un ingreso, tres destinos.`

**Notas del presentador:**
`POST /auth/login` identifica el rol; después `/dueno/login` o `/veterinario/login` entrega el JWT. Se guardan `token`, `rol` y `userId` en `localStorage`. El interceptor adjunta el Bearer token a cada petición y un 401 fuerza el cierre de sesión. Las rutas están protegidas por `authGuard` y `rolGuard`; la autorización real de escritura vive en el backend.

**Video:** Login → redirección automática según el rol.

---

### Slide 3 — NÚCLEO — Agenda de citas

**Título sugerido:** `CITA EN UN GESTO`

**Contexto:** `Varias mascotas, una reserva.`

**Notas del presentador:**
El dueño elige una o varias mascotas, escribe un motivo de al menos 8 caracteres y confirma. OpenRouter puede sugerir la especialidad; si no hay clave o falla, se elige manualmente. Reglas: 30 minutos por mascota, máximo 5 mascotas por cita, lunes a sábado de 09:00–13:00 y 14:00–18:00 en hora de Bogotá. El backend elige al veterinario activo con menor carga, aplica bloqueo pesimista y evita solapamientos. Cancelación del cliente con al menos 24 horas de antelación.

**Video:** Seleccionar mascotas → motivo → fecha → confirmar cita.

---

### Slide 4 — Tratamientos e inventario

**Título sugerido:** `TRAZABILIDAD TOTAL`

**Contexto:** `Cada tratamiento descuenta stock.`

**Notas del presentador:**
Desde la ficha clínica se asigna un tratamiento. En una sola transacción se valida que la mascota esté activa y que haya stock, se guarda el tratamiento como pendiente, se descuenta una unidad y se incrementa el contador de vendidas. La confirmación muestra el medicamento, las unidades descontadas y el stock restante. Después se puede alternar entre completado y pendiente.

**Video:** Asignar tratamiento → pantalla de confirmación con stock restante.

---

### Slide 5 — NÚCLEO — Alta y facturación

**Título sugerido:** `ALTA, SIN FRICCIÓN`

**Contexto:** `Cuenta cerrada, factura emitida.`

**Notas del presentador:**
La ficha clínica muestra la cuenta parcial: días de estadía (mínimo 1), tarifa diaria vigente, tratamientos aún no facturados y total. Al confirmar “Dar de alta y facturar”, la mascota pasa a inactiva, se fija la fecha de alta y se emite la `Factura` en estado `PENDIENTE`. Los importes quedan congelados: `subtotal estadía + subtotal tratamientos = total`. Se publica un evento de dominio que dispara el correo.

**Video:** Ver cuenta parcial → confirmar alta → ver factura en el listado.

---

### Slide 6 — NÚCLEO — Correo de cuenta de cobro

**Título sugerido:** `LA CUENTA TE ENCUENTRA`

**Contexto:** `Llega al correo del dueño.`

**Notas del presentador:**
El evento de alta produce un correo con el total y un enlace a `/cliente/cuentas/{facturaId}`. El asunto sigue el formato `Vetopia - Cuenta de cobro Nro. X`. El enlace exige login: las rutas están protegidas y el backend valida la propiedad de la mascota. El estado pasa a `ENVIADA`. Si el correo falla, la factura ya existe y el veterinario o el administrador pueden reenviarlo manualmente. El envío está envuelto en `try/catch`, así que un problema SMTP nunca rompe la facturación.

**Video:** Bandeja de entrada → abrir correo → clic en “Mis cuentas”.

---

### Slide 7 — NÚCLEO — Portal del dueño

**Título sugerido:** `RECIBIDA`

**Contexto:** `Tus cuentas, en un lugar.`

**Notas del presentador:**
En `/cliente/cuentas` el dueño ve sus facturas con estado, fecha y total. El estado interno `ENVIADA` se muestra como **Recibida**, porque es el dueño quien recibe la cuenta, no quien la envía. Los estados visibles son **Pendiente**, **Recibida** y **Pagada**. Desde el detalle puede descargar la factura en PDF y continuar al pago. El backend filtra por dueño autenticado: intentar abrir la cuenta de otro cliente es bloqueado.

**Video:** Listado → detalle de una cuenta → descarga de factura.

---

### Slide 8 — NÚCLEO — Confirmación de pago

**Título sugerido:** `CONFIRMAR ES PAGAR`

**Contexto:** `Un clic, un comprobante.`

**Notas del presentador:**
El botón visible dice **Pagar**; la pantalla se llama “Pagar cuenta de cobro” y el resultado “Pago confirmado”. La petición la resuelve el servidor: valida propiedad, estado y total mayor que cero; actualiza de forma condicional con una actualización `WHERE estado <> PAGADA` más `@Version`; guarda `fechaPago`, `referenciaPago` con formato `VT-{facturaId}-{UUID corto}` y `valorPagado`; publica el evento de confirmación. Repetir el pago devuelve la misma referencia y no duplica nada. El comprobante PDF se descarga desde el detalle. Todo ocurre dentro del sistema: no hay credenciales externas, webhooks, comisiones ni movimientos de dinero. Esos conceptos pertenecen a estas notas, jamás al slide.

**Video:** Clic en Pagar → confirmar → ver referencia → descargar comprobante.

---

### Slide 9 — NÚCLEO — Historial clínico

**Título sugerido:** `HISTORIAL, SIEMPRE`

**Contexto:** `PDF o Excel, en un clic.`

**Notas del presentador:**
El veterinario en la ficha clínica y el dueño en el detalle de la mascota tienen el componente de exportación con botones **PDF** y **Excel**. El endpoint construye un reporte tabular con datos de la mascota y del dueño, columnas de fecha, medicamento, veterinario, precio y factura, y una fila de total. Se valida la propiedad antes de generar nada. La fábrica de reportes elige OpenPDF o Apache POI. El navegador descarga el archivo como `Blob` con nombre sanitizado.

**Video:** Clic en historial → elegir PDF → archivo descargado.

---

### Slide 10 — Configuración de tarifa

**Título sugerido:** `UN DÍGITO, TODO CUADRA`

**Contexto:** `La tarifa manda.`

**Notas del presentador:**
En `/admin/configuracion` el administrador consulta y actualiza la tarifa diaria en COP, con validación de valor mayor o igual a cero. El valor se guarda en la fila única de configuración de la clínica y se usa al calcular cuentas nuevas. Las facturas ya emitidas conservan la tarifa copiada, así que cambiar el valor nunca reescribe el historial. La misma pantalla muestra la URL del portal que se incluye en los correos.

**Video:** Abrir configuración → cambiar tarifa → guardar.

---

### Slide 11 — NÚCLEO — Reportes del administrador

**Título sugerido:** `EL PULSO DEL NEGOCIO`

**Contexto:** `Ventas, cobros e inventario.`

**Notas del presentador:**
El dashboard reúne KPIs: mascotas, mascotas en tratamiento, tratamientos de los últimos 30 días, ventas y ganancias en COP. Incluye ranking de los 3 tratamientos más aplicados y top 6 de medicamentos del último mes. El panel de reportes exporta ventas mensuales, inventario y cobros en PDF o Excel, con selector de mes y año. El resumen de cobros muestra pendientes, recibidas, pagadas y total por cobrar; las facturas semilla quedan fuera de esos contadores para que el panel refleje solo operaciones reales.

**Video:** Dashboard → elegir mes → exportar cobros en PDF.

---

### Slide 12 — Alertas de inventario

**Título sugerido:** `ALERTAS QUE ANTICIPAN`

**Contexto:** `Antes de quedarte sin stock.`

**Notas del presentador:**
La tarjeta consulta los medicamentos cuyas unidades disponibles están en o por debajo de su umbral. Cada fila muestra consumo de los últimos 30 días y una cantidad sugerida: si hay consumo se calcula `máximo(0, consumo - disponibles)`; si no, se repone hasta el umbral. El umbral se edita desde la propia tabla con validación de valor no negativo. Hay ocho medicamentos semilla en alerta para que el dashboard nunca nazca vacío, sin llenarlo de cientos de filas.

**Video:** Abrir dashboard → ver tabla de alertas → editar un umbral.

---

### Slide 13 — Cierre

**Título sugerido:** `PRECISIÓN EN EL CUIDADO ANIMAL`

**Contexto:** `Vetopia.`

**Notas del presentador:**
Cierra con la frase de marca. Si quieres un segundo renglón técnico en las notas: Spring Boot 3.5.4 y Java 17 en el backend; Angular 19 y Tailwind 4 en el frontend; H2, JWT, OpenPDF, Apache POI y OpenRouter como apoyo. Todo probado con 45 pruebas automatizadas.

**Video:** ninguno. Vuelve al logo y al acento menta de la portada.

---

## 8. Ejemplo de slide resuelto

Para que veas el nivel de síntesis esperado:

```text
SLIDE 08

LA CUENTA TE ENCUENTRA

Llega al correo del dueño.

┌────────────────────────────────┐
│                                │
│             ▶                  │
│                                │
│  VIDEO                         │
└────────────────────────────────┘

NOTAS DEL PRESENTADOR:
Al dar de alta se publica un evento. El listener envía el correo
con el total y el enlace a /cliente/cuentas/{facturaId}, que exige
login. El estado pasa a ENVIADA. Si SMTP falla, la factura existe
y se puede reenviar desde la ficha clínica.
```

Observa que en el slide visible **no** aparece la palabra técnica, ni bullets, ni capturas. Las notas sí explican el flujo completo.

---

## 9. Entregable

Devuélveme:

1. La **plantilla editada** con los slides completados, en el mismo formato en que me la diste.
2. Debajo, un bloque `### Notas del presentador` por slide con el detalle que te indico.
3. Un último bloque `### Pendientes por grabar` con la lista de videos en orden: uno por línea, usando solo el nombre del flujo.

No me expliques las decisiones de diseño. No añadas texto extra. Si algo de la plantilla entra en conflicto con estas reglas, **gana la plantilla en lo visual y gana este prompt en lo textual**.

Necesito que generes un archivo llamado contexto.md donde expliques que has hecho, que funcionalidades nuevas hiciste, que esta fallando, que generaste, que arquitectura usaste, como se estan realizando las conexiones hacia afuera y todo lo necesario para que un agente pueda continuar.