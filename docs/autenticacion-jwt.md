# Autenticación JWT, Guards por Rol, Cierre de Sesión y Redirección Automática

## Índice

1. [Resumen general](#1-resumen-general)
2. [Backend — Spring Security](#2-backend--spring-security)
3. [Frontend — Angular](#3-frontend--angular)
4. [Flujo completo de autenticación](#4-flujo-completo-de-autenticación)
5. [Peticiones en Postman](#5-peticiones-en-postman)

---

## 1. Resumen general

El sistema tiene tres roles de usuario: **VETERINARIO**, **ADMINISTRADOR** y **CLIENTE**. Cada uno accede a un portal distinto. La autenticación usa JWT (JSON Web Token): el backend genera el token al hacer login y el frontend lo adjunta en cada petición HTTP mediante un interceptor.

Los requisitos implementados son:

| Requisito | Dónde se implementa |
|---|---|
| Autenticación con JWT | `AuthService` + interceptor `authInterceptor` |
| Restricción de acceso por rol | `authGuard` + `rolGuard` en las rutas |
| Cerrar sesión | `AuthService.logout()` conectado a los tres headers |
| Redirección desde la home si hay JWT | `LandingPageComponent.ngOnInit()` |
| Crear/actualizar/eliminar dueños y mascotas solo con JWT de VETERINARIO | `SecurityConfig` (`hasAuthority('VETERINARIO')`) |
| Crear veterinarios solo con JWT de ADMIN | `SecurityConfig` (`hasAuthority('ADMIN')`) |

---

## 2. Backend — Spring Security

### 2.1 Arquitectura de login

El backend tiene **dos sistemas de login paralelos**:

```
POST /auth/login
    └── LoginRestController
        └── LoginServiceImpl
            ├── Busca en tabla veterinarios (comparación de contraseña en texto plano)
            ├── Busca en tabla administradores
            └── Busca en tabla duenos
            → Devuelve: { id, rol, correo }   ← NO devuelve JWT

POST /veterinario/login
    └── VeterinarioRestController
        └── Spring Security AuthenticationManager (BCrypt)
            → Devuelve: "eyJhbGci..."   ← JWT como string plano

POST /dueno/login
    └── DuenoRestController
        └── Spring Security AuthenticationManager (BCrypt)
            → Devuelve: "eyJhbGci..."   ← JWT como string plano
```

> `/auth/login` identifica quién es el usuario y qué rol tiene.  
> `/veterinario/login` y `/dueno/login` generan el JWT real de Spring Security.

### 2.2 Generación del JWT — `JWTGenerator`

El token lo genera `JWTGenerator.generateToken()`. El payload solo contiene:

```json
{
  "sub": "correo@ejemplo.com",
  "iat": 1700000000,
  "exp": 1700700000
}
```

> **Importante:** el token **no incluye el rol** en su payload. Por eso el frontend guarda el rol por separado en `localStorage`.

### 2.3 Validación del JWT — `JWTAuthenticationFilter`

En cada petición entrante, el filtro:
1. Extrae el header `Authorization: Bearer <token>`
2. Valida la firma con `JWTGenerator.validateToken()`
3. Carga el usuario con `CustomUserDetailService`
4. Pone la autenticación en `SecurityContextHolder`

### 2.4 Endpoints de `/details` (nuevo)

Se agregó `GET /dueno/details` y `GET /veterinario/details`. Leen el correo del usuario autenticado desde `SecurityContextHolder` y devuelven el DTO del usuario. Estos endpoints requieren JWT válido.

### 2.5 SecurityConfig — reglas de acceso

```
/h2/**                    → permitAll
/dueno/login              → permitAll
/veterinario/login        → permitAll
/dueno/details            → authenticated
/veterinario/details      → authenticated
POST /dueno               → hasAuthority('VETERINARIO')
PUT  /dueno/**            → hasAuthority('VETERINARIO')
DELETE /dueno/**          → hasAuthority('VETERINARIO')  ← nuevo
POST /mascota             → hasAuthority('VETERINARIO')
PUT  /mascota/**          → hasAuthority('VETERINARIO')
DELETE /mascota/**        → hasAuthority('VETERINARIO')  ← nuevo
POST /veterinario         → hasAuthority('ADMIN')
/mascota/**               → authenticated  (antes estaba mal escrito /mascotas/**)
cualquier otra            → permitAll
```

> Las autoridades se leen de la tabla `roles` (`VETERINARIO`, `ADMIN`, `DUENO`) y se cargan en el filtro JWT desde `CustomUserDetailService`. Se usa `hasAuthority` y no `hasRole` porque esos nombres **no** llevan el prefijo `ROLE_`. Ojo: en el backend el administrador es `ADMIN`, mientras que el frontend guarda `ADMINISTRADOR` en `localStorage`.
>
> Las operaciones de escritura exigen **las dos cosas**: `authenticated()` (el mismo mecanismo que usan los `/details`, es decir, JWT válido; sin él da `401`) **y** la autoridad del rol (si es otro rol da `403`). En el DSL esto se expresa con `AuthorizationManagers.allOf(AuthenticatedAuthorizationManager.authenticated(), AuthorityAuthorizationManager.hasAuthority(...))`, porque no se pueden encadenar `.authenticated()` y `.hasAuthority()` en una sola regla: se registrarían dos reglas distintas y ganaría la primera.
>
> Resultado: sin token → `401 Unauthorized` (lo responde `JwtAuthEntryPoint`); con token válido pero de otro rol → `403 Forbidden`. El frontend ya adjunta el token automáticamente con `authInterceptor`.
>
> En resumen: **crear, actualizar y eliminar dueños y mascotas es exclusivo del veterinario autenticado**. El alta de veterinarios es exclusiva del administrador. Los `GET` conservan las reglas que ya tenían.

---

## 3. Frontend — Angular

### 3.1 `AuthService` — `src/app/service/auth.service.ts`

Servicio central de autenticación. Gestiona el ciclo de vida de la sesión.

**Claves en `localStorage`:**

| Clave | Valor | Ejemplo |
|---|---|---|
| `token` | JWT string | `eyJhbGci...` |
| `rol` | Rol del usuario | `VETERINARIO` |
| `userId` | Id numérico | `3` |

**Método `login(credenciales)`:**

```
1. POST /auth/login  →  { id, rol, correo }
       ↓
2. Si rol === 'CLIENTE'       → POST /dueno/login       → JWT
   Si rol === 'VETERINARIO'   → POST /veterinario/login → JWT
   Si rol === 'ADMINISTRADOR' → POST /veterinario/login → JWT
       ↓
3. localStorage.setItem('token', jwt)
   localStorage.setItem('rol', rol)
   localStorage.setItem('userId', id)
       ↓
4. Devuelve ResultadoLogin al componente para que navegue
```

**Otros métodos:**

```typescript
logout()          // Elimina token, rol y userId de localStorage
estaAutenticado() // true si existe el token
getRol()          // 'VETERINARIO' | 'CLIENTE' | 'ADMINISTRADOR' | null
getId()           // número
```

### 3.2 Interceptor — `src/app/auth.interceptor.ts`

Intercepta **todas** las peticiones HTTP salientes y agrega el header de autorización si hay token.

```
// Antes del interceptor:
GET /mascota/all

// Después del interceptor:
GET /mascota/all
Authorization: Bearer eyJhbGci...
```

Se registra en `app.config.ts`:
```typescript
provideHttpClient(withInterceptors([authInterceptor]))
```

Esto equivale al `AppModule` del profesor:
```typescript
// Clase (Angular con módulos — lo del profesor)
providers: [{ provide: HTTP_INTERCEPTORS, useClass: AuthInterceptor, multi: true }]

// Funcional (Angular standalone — tu proyecto)
provideHttpClient(withInterceptors([authInterceptor]))
```

### 3.3 Guards — `src/app/guards/`

#### `authGuard` — `src/app/guards/auth.guard.ts`

Verifica que haya un token en `localStorage`. Si no hay, redirige a `/login`.

```
Usuario visita /veterinario/mascotas
        ↓
¿Hay token?  NO  →  redirige a /login
             SÍ  →  continúa al rolGuard
```

#### `rolGuard` — `src/app/guards/rol.guard.ts`

Función fábrica: recibe los roles permitidos para esa ruta y devuelve un guard.

```
Usuario visita /admin/dashboard  (rolGuard(['ADMINISTRADOR']))
        ↓
¿rol === 'ADMINISTRADOR'?  NO  →  redirige a /error
                           SÍ  →  accede a la página
```

Uso en las rutas:
```typescript
{
  path: 'admin/dashboard',
  component: DashboardComponent,
  canActivate: [authGuard, rolGuard(['ADMINISTRADOR'])]
}
```

Los dos guards se ejecutan en orden: primero verifica autenticación, luego verifica rol.

### 3.4 Rutas protegidas — `app.routes.ts`

| Grupo | Rutas | Guards |
|---|---|---|
| Público | `/`, `/login`, `/error` | ninguno |
| Veterinario | `/veterinario/**` | `authGuard` + `rolGuard(['VETERINARIO'])` |
| Administrador | `/admin/**` | `authGuard` + `rolGuard(['ADMINISTRADOR'])` |
| Cliente | `/cliente/**` | `authGuard` + `rolGuard(['CLIENTE'])` |
| Wildcard | `**` | redirige a `/error` |

### 3.5 Redirección desde la landing — `LandingPageComponent`

Al cargar la página principal (`/`), `ngOnInit` verifica si hay sesión activa:

```typescript
ngOnInit(): void {
  if (!this.auth.estaAutenticado()) return; // sin sesión, muestra la landing normal

  const rol = this.auth.getRol();
  const id  = this.auth.getId();

  if (rol === 'VETERINARIO')    → /veterinario/mascotas?veterinarioId=3
  if (rol === 'CLIENTE')        → /cliente/mascotas?duenoId=5
  if (rol === 'ADMINISTRADOR')  → /admin/dashboard?adminId=1
}
```

### 3.6 Cierre de sesión — headers

Los tres headers llaman a `auth.logout()` antes de navegar a `/login`:

| Header | Método |
|---|---|
| `HeaderVeterinarioComponent` | `navigateToLogin()` |
| `HeaderAdminComponent` | `navigateToLogin()` |
| `HeaderClienteComponent` | `cerrarSesion()` |

`logout()` elimina `token`, `rol` y `userId` de `localStorage`. Después de eso, si el usuario intenta volver a una ruta protegida, `authGuard` lo redirige a `/login`.

---

## 4. Flujo completo de autenticación

```
[Usuario ingresa correo + contraseña]
        ↓
POST /auth/login
        ↓
Respuesta: { id: 3, rol: "VETERINARIO", correo: "vet@vetopia.com" }
        ↓
POST /veterinario/login  (con correo + contraseña)
        ↓
Respuesta: "eyJhbGciOiJIUzUxMiJ9..."  (JWT)
        ↓
localStorage: { token: "eyJ...", rol: "VETERINARIO", userId: "3" }
        ↓
navigate('/veterinario/mascotas?veterinarioId=3')
        ↓
[Cada petición HTTP lleva Authorization: Bearer eyJ...]
        ↓
[Al cerrar sesión: localStorage se limpia → guard redirige a /login]
```

---

## 5. Peticiones en Postman

Base URL: `http://localhost:8090`

---

### 5.1 Login unificado (identifica rol)

```
POST http://localhost:8090/auth/login
Content-Type: application/json
```

**Body (veterinario):**
```json
{
  "correo": "veterinario@vetopia.com",
  "contrasena": "vet123"
}
```

**Body (cliente):**
```json
{
  "correo": "cliente@vetopia.com",
  "contrasena": "dueno123"
}
```

**Respuesta exitosa `200`:**
```json
{
  "id": 3,
  "rol": "VETERINARIO",
  "correo": "veterinario@vetopia.com"
}
```

**Respuesta error `401`:**
```json
{
  "message": "Credenciales incorrectas."
}
```

---

### 5.2 Login de veterinario / administrador (obtiene JWT)

```
POST http://localhost:8090/veterinario/login
Content-Type: application/json
```

**Body (veterinario):**
```json
{
  "correo": "veterinario@vetopia.com",
  "contrasena": "vet123"
}
```

**Body (administrador, para el paso 5.6):**
```json
{
  "correo": "admin@vetopia.com",
  "contrasena": "admin123"
}
```

**Respuesta exitosa `200`:** string plano (no JSON)
```
eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJ2ZXRlcmluYXJpb0B2ZXRvcGlhLmNvbSIs...
```

---

### 5.3 Login de cliente (obtiene JWT)

```
POST http://localhost:8090/dueno/login
Content-Type: application/json
```

**Body:**
```json
{
  "correo": "cliente@vetopia.com",
  "contrasena": "dueno123"
}
```

**Respuesta exitosa `200`:** string plano (no JSON)
```
eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJjbGllbnRlQHZldG9waWEuY29tIiwi...
```

---

### 5.4 Detalles del veterinario autenticado (requiere JWT)

```
GET http://localhost:8090/veterinario/details
Authorization: Bearer <token del paso 5.2>
```

Sin body. **Respuesta `200`:**
```json
{
  "id": 3,
  "cedula": "12345678",
  "nombre": "Dr. Juan Pérez",
  "correo": "veterinario@vetopia.com",
  "especialidad": "Cirugía",
  "numeroAtenciones": 15,
  "estado": "ACTIVO",
  "urlFoto": "https://..."
}
```

**Respuesta sin token `401`:** vacía (manejada por `JwtAuthEntryPoint`)

---

### 5.5 Detalles del dueño autenticado (requiere JWT)

```
GET http://localhost:8090/dueno/details
Authorization: Bearer <token del paso 5.3>
```

Sin body. **Respuesta `200`:**
```json
{
  "id": 5,
  "cedula": "9876543210",
  "nombre": "María García",
  "correo": "cliente@vetopia.com",
  "contrasena": "$2a$10$...",
  "celular": "3001234567"
}
```

---

### 5.6 Registrar veterinario (requiere JWT de ADMIN)

```
POST http://localhost:8090/veterinario
Content-Type: application/json
Authorization: Bearer <token del paso 5.2, con rol ADMIN>
```

> Solo el rol `ADMIN` puede crear veterinarios. Sin token devuelve `401`; con un token de veterinario o cliente devuelve `403`.

**Body:**
```json
{
  "cedula": "12345678",
  "nombre": "Dr. Juan Pérez",
  "correo": "veterinario@vetopia.com",
  "contrasena": "vet123",
  "especialidad": "Cirugía",
  "numeroAtenciones": 0,
  "estado": "Activo",
  "urlFoto": ""
}
```

**Respuesta `201`:** objeto `Veterinario` con id asignado.

---

### 5.7 Registrar cliente/dueño (requiere JWT de VETERINARIO)

```
POST http://localhost:8090/dueno
Content-Type: application/json
Authorization: Bearer <token del paso 5.2>
```

> Solo el rol `VETERINARIO` puede crear dueños. Sin token devuelve `401`; con un token de cliente o administrador devuelve `403`.

**Body:**
```json
{
  "cedula": "9876543210",
  "nombre": "María García",
  "correo": "cliente@vetopia.com",
  "contrasena": "dueno123",
  "celular": "3001234567"
}
```

**Respuesta `201`:** objeto `Dueno` con id asignado.

---

### 5.8 Registrar mascota (requiere JWT de VETERINARIO)

```
POST http://localhost:8090/mascota?duenoId=5
Content-Type: application/json
Authorization: Bearer <token del paso 5.2>
```

> El `duenoId` va **en la URL** (query param), no en el body. Solo el rol `VETERINARIO` puede crear mascotas. Sin token devuelve `401`; con un token de cliente o administrador devuelve `403`. El service fuerza el estado a `Activo` e ignora cualquier `id` que venga en el JSON.

**Body:**
```json
{
  "nombre": "Max",
  "especie": "Perro",
  "raza": "Criollo",
  "edad": 2,
  "sexo": "Macho",
  "imagen": "https://ejemplo.com/max.jpg",
  "pesoKg": 8.5,
  "color": "Café",
  "fechaIngreso": "2026-11-17"
}
```

> Valores aceptados: `especie` = `Perro` / `Gato` / `Otro`; `sexo` = `Macho` / `Hembra`. `color` y `fechaIngreso` son obligatorios.

**Respuesta `200`:** objeto `Mascota` con id asignado.

---

### 5.9 Actualizar cliente/dueño (requiere JWT de VETERINARIO)

```
PUT http://localhost:8090/dueno/5
Content-Type: application/json
Authorization: Bearer <token del paso 5.2>
```

> El id va en la URL. El controlador reemplaza el registro con los datos recibidos, así que envía todos los campos. Sin token devuelve `401`; con token de otro rol devuelve `403`.

**Body:**
```json
{
  "cedula": "9876543210",
  "nombre": "María García",
  "correo": "cliente@vetopia.com",
  "contrasena": "dueno123",
  "celular": "3001234567"
}
```

**Respuesta `200`:** objeto `DuenoDTO` actualizado.

---

### 5.10 Actualizar mascota (requiere JWT de VETERINARIO)

```
PUT http://localhost:8090/mascota/12
Content-Type: application/json
Authorization: Bearer <token del paso 5.2>
```

> El id va en la URL. Si no se envían `dueno`, `estado` o `imagen`, el service conserva los valores actuales. Sin token devuelve `401`; con token de otro rol devuelve `403`.

**Body:**
```json
{
  "nombre": "Max",
  "especie": "Perro",
  "raza": "Criollo",
  "edad": 3,
  "sexo": "Macho",
  "imagen": "https://ejemplo.com/max.jpg",
  "pesoKg": 9.2,
  "color": "Café",
  "fechaIngreso": "2026-11-17",
  "estado": "Activo"
}
```

**Respuesta `200`:** objeto `Mascota` actualizado.

---

### 5.11 Cambiar estado de una mascota (requiere JWT de VETERINARIO)

```
PUT http://localhost:8090/mascota/12/estado?estado=Inactivo
Authorization: Bearer <token del paso 5.2>
```

Sin body. El estado va como query param (`Activo` / `Inactivo`). También está cubierto por la regla `PUT /mascota/**`. **Respuesta `200`** vacía.

---

### 5.12 Eliminar cliente/dueño (requiere JWT de VETERINARIO)

```
DELETE http://localhost:8090/dueno/5
Authorization: Bearer <token del paso 5.2>
```

Sin body. Borra el dueño y, en cascada, sus mascotas y tratamientos. Sin token devuelve `401`; con token de otro rol devuelve `403`. **Respuesta `204 No Content`**.

---

### 5.13 Eliminar mascota (requiere JWT de VETERINARIO)

```
DELETE http://localhost:8090/mascota/12
Authorization: Bearer <token del paso 5.2>
```

Sin body. Borra la mascota y sus tratamientos en cascada. Sin token devuelve `401`; con token de otro rol devuelve `403`. **Respuesta `200`** vacía (el controlador no devuelve contenido).

---

### 5.14 Listar todos los veterinarios

```
GET http://localhost:8090/veterinario/all
```

Sin body. Este endpoint es público (`permitAll`); el interceptor del frontend igualmente adjunta el token cuando hay sesión.

---

### 5.15 Listar todos los clientes

```
GET http://localhost:8090/dueno/all
```

Sin body. También es público; el token no es obligatorio.

---

### 5.16 Listar mascotas de un cliente

```
GET http://localhost:8090/dueno/{id}/mascotas
```

Ejemplo: `GET http://localhost:8090/dueno/5/mascotas`

Sin body, token opcional (endpoint bajo `/dueno/**`, no protegido). Si se usa el endpoint del controlador de mascotas `GET http://localhost:8090/mascota/dueno/{duenoId}`, sí requiere `Authorization: Bearer <token>` porque cae bajo la regla `/mascota/**`.

---

### 5.17 Resumen rápido: crear / actualizar / eliminar Dueño y Mascota en Postman

Base URL: `http://localhost:8090`. Todas las peticiones de esta sección necesitan el header:

```
Authorization: Bearer {{jwt_token}}
```

Y las que llevan JSON, además:

```
Content-Type: application/json
```

#### Paso 0 — Obtener el JWT de VETERINARIO

```
POST http://localhost:8090/veterinario/login
Content-Type: application/json
```

**Body:**
```json
{
  "correo": "veterinario@vetopia.com",
  "contrasena": "vet123"
}
```

La respuesta es el JWT en texto plano (sin comillas). Cópialo en la variable de entorno `jwt_token` de Postman.

#### Dueños

**Crear**
```
POST http://localhost:8090/dueno
Content-Type: application/json
Authorization: Bearer {{jwt_token}}
```
```json
{
  "cedula": "9876543210",
  "nombre": "María García",
  "correo": "cliente@vetopia.com",
  "contrasena": "dueno123",
  "celular": "3001234567"
}
```
→ `201`. Guarda el `id` devuelto como `{{duenoId}}`. Si el correo o la cédula ya existen, el backend devuelve `400`; cámbialos por valores únicos.

**Actualizar**
```
PUT http://localhost:8090/dueno/{{duenoId}}
Content-Type: application/json
Authorization: Bearer {{jwt_token}}
```
```json
{
  "cedula": "9876543210",
  "nombre": "María García Actualizada",
  "correo": "cliente@vetopia.com",
  "contrasena": "dueno123",
  "celular": "3001234567"
}
```
→ `200` con el `DuenoDTO` actualizado.

**Eliminar**
```
DELETE http://localhost:8090/dueno/{{duenoId}}
Authorization: Bearer {{jwt_token}}
```
Sin body → `204 No Content`. Borra también sus mascotas y tratamientos en cascada.

#### Mascotas

**Crear** (el `duenoId` va en la URL, no en el body)
```
POST http://localhost:8090/mascota?duenoId={{duenoId}}
Content-Type: application/json
Authorization: Bearer {{jwt_token}}
```
```json
{
  "nombre": "Max",
  "especie": "Perro",
  "raza": "Criollo",
  "edad": 2,
  "sexo": "Macho",
  "imagen": "https://ejemplo.com/max.jpg",
  "pesoKg": 8.5,
  "color": "Café",
  "fechaIngreso": "2026-11-17"
}
```
→ `200`. Guarda el `id` devuelto como `{{mascotaId}}`.

**Actualizar**
```
PUT http://localhost:8090/mascota/{{mascotaId}}
Content-Type: application/json
Authorization: Bearer {{jwt_token}}
```
```json
{
  "nombre": "Max",
  "especie": "Perro",
  "raza": "Criollo",
  "edad": 3,
  "sexo": "Macho",
  "imagen": "https://ejemplo.com/max.jpg",
  "pesoKg": 9.2,
  "color": "Café",
  "fechaIngreso": "2026-11-17",
  "estado": "Activo"
}
```
→ `200` con la mascota actualizada.

**Cambiar estado**
```
PUT http://localhost:8090/mascota/{{mascotaId}}/estado?estado=Inactivo
Authorization: Bearer {{jwt_token}}
```
Sin body → `200` vacío. Usa `estado=Activo` o `estado=Inactivo`.

**Eliminar**
```
DELETE http://localhost:8090/mascota/{{mascotaId}}
Authorization: Bearer {{jwt_token}}
```
Sin body → `200` vacío.

#### Probar que la seguridad funciona

| Petición | Resultado esperado |
|---|---|
| `POST /dueno` sin header `Authorization` | `401 Unauthorized` |
| `POST /mascota?duenoId={{duenoId}}` sin header `Authorization` | `401 Unauthorized` |
| Cualquiera de las anteriores con token de **cliente** (`POST /dueno/login`) | `403 Forbidden` |
| Cualquiera de las anteriores con token de **administrador** | `403 Forbidden` |
| Cualquiera con el token de **veterinario** del paso 0 | `201` / `200` / `204` según la operación |

> El token de administrador se obtiene con `POST /veterinario/login` usando `{"correo":"admin@vetopia.com","contrasena":"admin123"}` y solo sirve para `POST /veterinario` (§5.6).

---

### Cómo configurar el token en Postman

**Opción A — Manual por petición:**
1. Hacer `POST /veterinario/login` o `POST /dueno/login`
2. Copiar el texto de la respuesta (el JWT)
3. En la pestaña **Authorization** seleccionar tipo **Bearer Token**
4. Pegar el JWT en el campo Token

**Opción B — Variable de entorno (recomendado):**
1. Crear un entorno en Postman con la variable `jwt_token`
2. Después del login, copiar el token y pegarlo como valor de `jwt_token`
3. En el header de cada petición protegida usar: `Authorization: Bearer {{jwt_token}}`

> **Nota sobre expiración:** el token expira en **~11 minutos** (`EXPIRATION_TIME = 700000` ms en `JWTGenerator`). Si una petición devuelve `401` después de un rato, es necesario hacer login nuevamente.
