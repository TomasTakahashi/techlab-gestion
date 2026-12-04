# TechLab - Gestión de productos y pedidos

API REST para gestionar el catálogo de productos de TechLab (con categorías) y los pedidos de los clientes, con control de stock. Los usuarios se registran e inician sesión con un token JWT: los clientes hacen sus propios pedidos y el administrador gestiona el catálogo. Incluye un front en HTML, CSS y JavaScript para usarla desde el navegador.

Proyecto final del curso **Java Back-End** de Talento Tech. La versión de consola de la pre-entrega quedó marcada con el tag [`pre-entrega`](https://github.com/TomasTakahashi/techlab-gestion/tree/pre-entrega).

## Tecnologías

- Java 25
- Spring Boot 4.1 (Spring Web MVC, Spring Data JPA, Bean Validation)
- Spring Security, con autenticación por token JWT (biblioteca jjwt) y contraseñas cifradas con BCrypt
- Hibernate 7
- MySQL 9.7, en un contenedor de Docker
- Flyway, para las migraciones de la base de datos
- springdoc-openapi, para la documentación interactiva de la API (Swagger UI)
- Lombok
- Maven Wrapper (no hace falta instalar Maven)
- Testcontainers, para los tests de integración

## Requisitos

- JDK 25
- Docker Desktop, para levantar MySQL y correr los tests. También se puede usar un MySQL propio (ver más abajo).

## Cómo ejecutarlo

### 1. Levantar MySQL

```bash
docker compose up -d
```

Levanta MySQL 9.7 en el puerto **3307**, con la base `techlab` y el usuario `techlab` (contraseña `techlab`). Los datos se guardan en un volumen de Docker. `docker compose down` lo apaga sin borrar los datos.

**Con un MySQL propio:** alcanza con una base vacía y estas variables de entorno, sin modificar ningún archivo:

```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/techlab"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="tu-contraseña"
```

### 2. Iniciar la API

```bash
./mvnw spring-boot:run       # Linux / macOS
.\mvnw spring-boot:run       # Windows
```

La API queda en `http://localhost:8080`. Al arrancar, Flyway crea las tablas y carga las categorías iniciales, y se crea el usuario administrador si todavía no existe:

| Email | Contraseña | Rol |
|---|---|---|
| `admin@techlab.com` | `admin1234` | ADMIN |

Son valores de desarrollo; se cambian con variables de entorno (ver [Usuarios y autenticación](#usuarios-y-autenticación)).

### 3. Abrir el front

Abrir `front/index.html` con **Live Server** (extensión de VS Code), que lo sirve en `http://127.0.0.1:5500`.

- **Sin sesión:** se ven y filtran los productos.
- **Con una cuenta de cliente** (botón **Crear cuenta**, con un email y una contraseña de al menos 8 caracteres): además se arman, ven y cancelan los pedidos propios.
- **Como administrador:** además se crean, editan y eliminan productos, y se ven los pedidos de todos los clientes, con el email de cada uno.

La sesión se mantiene al recargar la página hasta que el token vence (2 horas) o se toca **Salir**.

La API acepta peticiones de ese origen (CORS). Para usar otro, se define la variable `CORS_ORIGENES`, por ejemplo `CORS_ORIGENES=http://localhost:3000`.

### 4. Probar los endpoints

- **Swagger UI:** en **http://localhost:8080/swagger-ui.html** está la documentación interactiva. Muestra cada endpoint con sus parámetros, el JSON de ejemplo y los códigos de respuesta, y con **Try it out** se puede ejecutar desde el navegador. La descripción OpenAPI en JSON está en `/v3/api-docs`.
  - Para los endpoints protegidos (los que tienen un candado): ejecutar `POST /auth/login` con **Try it out**, copiar el `token` de la respuesta, tocar **Authorize** arriba a la derecha y pegarlo (sin la palabra `Bearer`). Desde ese momento Swagger lo manda en cada petición.
- **REST Client:** `pruebas.http` tiene todas las peticiones, incluidos los casos de error, listas para ejecutar con la extensión **REST Client** de VS Code. Primero hay que ejecutar las tres peticiones de la sección **Autenticación** (login del admin y registro de dos clientes): el resto del archivo toma los tokens de esas respuestas.

## Tests

```bash
./mvnw verify
```

Testcontainers levanta un MySQL 9.7 temporal, aplica las migraciones y verifica que la aplicación arranque contra esa base. `SeguridadIntegrationTest` prueba con MockMvc los permisos de cada rol, las respuestas 401 y 403, y que cada cliente vea solo sus pedidos. Necesita Docker.

## Usuarios y autenticación

La API no guarda sesiones: cada petición a un endpoint protegido tiene que mandar el token JWT en el header `Authorization`.

1. `POST /auth/login` con el email y la contraseña (o `POST /auth/registro` para crear una cuenta de cliente).
2. La respuesta trae el token y su vencimiento:
   ```json
   { "token": "eyJhbGciOiJIUzM4NCJ9...", "tipo": "Bearer", "vence": "2026-12-04T20:00:00Z", "email": "admin@techlab.com", "rol": "ADMIN" }
   ```
3. En las peticiones siguientes se manda `Authorization: Bearer eyJhbGciOiJIUzM4NCJ9...`.

| Quién | Qué puede hacer |
|---|---|
| Sin sesión | Ver productos y categorías, registrarse e iniciar sesión |
| USER (cliente) | Lo anterior, y crear, ver y cancelar **sus** pedidos |
| ADMIN | Todo: crear, modificar y eliminar productos, y ver y cancelar los pedidos de todos |

Las cuentas creadas con `/auth/registro` son siempre USER. El ADMIN lo crea la aplicación al arrancar.

| Variable de entorno | Para qué sirve | Valor por defecto |
|---|---|---|
| `JWT_SECRETO` | Clave con la que se firman los tokens. Tiene que tener al menos 32 caracteres; si no, la aplicación no arranca | Una clave de desarrollo |
| `JWT_EXPIRACION` | Cuánto dura un token, por ejemplo `30m`, `2h` o `1d` | `2h` |
| `ADMIN_EMAIL` | Email del administrador que se crea al arrancar | `admin@techlab.com` |
| `ADMIN_PASSWORD` | Contraseña de ese administrador | `admin1234` |

Fuera de desarrollo hay que definir al menos `JWT_SECRETO` y `ADMIN_PASSWORD`.

## Endpoints

Resumen de los endpoints. Los ejemplos de cada uno y los formatos de los datos están en Swagger UI. La columna **Acceso** indica quién puede usarlo: un usuario sin token recibe 401 y uno sin permiso, 403.

### Autenticación

| Método | Ruta | Descripción | Acceso | Respuestas |
|---|---|---|---|---|
| POST | `/auth/registro` | Crea una cuenta de cliente (USER) y devuelve el token | Público | 201, 400, 409 |
| POST | `/auth/login` | Devuelve un token para el email y la contraseña | Público | 200, 400, 401 |

```json
{ "email": "cliente@mail.com", "password": "cliente1234" }
```

### Productos

| Método | Ruta | Descripción | Acceso | Respuestas |
|---|---|---|---|---|
| GET | `/productos` | Lista todos los productos, ordenados por nombre | Público | 200 |
| GET | `/productos?nombre={texto}` | Busca por nombre; no distingue mayúsculas ni acentos | Público | 200 |
| GET | `/productos/categoria/{categoria}` | Productos de una categoría, por su nombre | Público | 200 |
| GET | `/productos/con-categoria` | Listado plano con el nombre de la categoría | Público | 200 |
| GET | `/productos/valor-inventario` | Suma de precio × stock de todos los productos | Público | 200 |
| GET | `/productos/{id}` | Un producto | Público | 200, 400, 404 |
| POST | `/productos` | Crea un producto | ADMIN | 201, 400, 401, 403, 404, 409 |
| PUT | `/productos/{id}` | Actualiza un producto | ADMIN | 200, 400, 401, 403, 404, 409 |
| DELETE | `/productos/{id}` | Elimina un producto; si figura en pedidos responde 409 | ADMIN | 204, 401, 403, 404, 409 |

```json
{ "nombre": "Teclado mecánico", "precio": 45000.50, "stock": 10, "categoriaId": 5 }
```

### Categorías

| Método | Ruta | Descripción | Acceso | Respuestas |
|---|---|---|---|---|
| GET | `/categorias` | Lista las categorías | Público | 200 |

Las categorías iniciales son Almacenamiento, Audio, Componentes, Monitores y Periféricos. Las carga la migración V2.

### Pedidos

| Método | Ruta | Descripción | Acceso | Respuestas |
|---|---|---|---|---|
| GET | `/pedidos` | Lista los pedidos del usuario (el ADMIN ve todos), del más reciente al más antiguo | USER, ADMIN | 200, 401 |
| GET | `/pedidos/{id}` | Un pedido con sus líneas, su total y el email de quien lo hizo | USER (si es suyo), ADMIN | 200, 401, 404 |
| POST | `/pedidos` | Crea un pedido a nombre del usuario y descuenta el stock | USER, ADMIN | 201, 400, 401, 404 |
| PUT | `/pedidos/{id}/cancelar` | Cancela el pedido y repone el stock | USER (si es suyo), ADMIN | 200, 401, 404, 409 |

Si un cliente pide o intenta cancelar un pedido de otro usuario, la respuesta es 404, como si no existiera.

```json
{ "items": [ { "productoId": 1, "cantidad": 2 }, { "productoId": 3, "cantidad": 1 } ] }
```

### Errores

Todos los errores usan el formato estándar **Problem Details** (RFC 9457). Si el error es de validación, la respuesta incluye además el detalle de cada campo:

```json
{
  "title": "Datos inválidos",
  "status": 400,
  "detail": "La solicitud tiene campos con errores",
  "instance": "/productos",
  "errores": { "nombre": "El nombre es obligatorio", "precio": "El precio debe ser mayor que cero" }
}
```

| Código | Cuándo |
|---|---|
| 400 | Datos inválidos, JSON mal formado, stock insuficiente, producto repetido en un pedido |
| 401 | Falta el token, venció o no es válido; email o contraseña incorrectos en el login |
| 403 | El usuario no tiene permiso, por ejemplo un cliente que intenta crear un producto |
| 404 | Producto, categoría o pedido inexistente, o pedido de otro usuario |
| 409 | Nombre de producto o email repetido, producto con pedidos, pedido ya cancelado, cambios simultáneos sobre los mismos datos |

## Estructura del proyecto

```
src/main/java/com/techlab/
├── config/       Configuración de CORS y de la documentación OpenAPI
├── controller/   Endpoints REST: reciben y devuelven DTOs
├── dto/          Lo que entra y sale de la API (records)
├── exception/    Excepciones de negocio y manejador global de errores
├── model/        Entidades JPA, con sus reglas de negocio
├── repository/   Acceso a datos con Spring Data JPA
├── security/     Spring Security: tokens JWT, filtro, usuarios, roles y admin inicial
└── service/      Casos de uso y transacciones
src/main/resources/
├── application.properties
└── db/migration/ Migraciones de Flyway (V1 a V6)
front/            index.html, styles.css y script.js
pruebas.http      Peticiones de prueba para REST Client
```

Una petición pasa primero por el filtro de seguridad, que valida el token, y después recorre las capas en este orden: **controller → service → repository → base de datos**. El controller valida el formato de los datos de entrada. El servicio aplica las reglas que necesitan consultar la base (por ejemplo, nombres repetidos) y define las transacciones. Las entidades protegen sus propias reglas, como que el precio sea positivo o que haya stock suficiente.

## Base de datos

El esquema lo crea y versiona **Flyway** con migraciones en SQL. Hibernate solo verifica que las entidades coincidan con las tablas (`ddl-auto=validate`).

| Versión | Cambio |
|---|---|
| V1 | Tabla `productos` (pre-entrega) |
| V2 | Tabla `categorias`, categorías iniciales y relación con productos |
| V3 | Tablas `pedidos` y `lineas_pedido`, y columna `version` en productos |
| V4 | Estado de los pedidos (confirmado o cancelado) |
| V5 | Tabla `usuarios`, con email, contraseña cifrada y rol |
| V6 | Usuario de cada pedido. Los pedidos anteriores quedan sin usuario y solo los ve el ADMIN |

Una migración que ya se ejecutó no se modifica: cada cambio se agrega en una versión nueva.

## Decisiones de diseño

- **`BigDecimal` para los precios, en lugar de `double`.** `double` no puede representar exactamente valores como 0,10, y en cálculos con dinero esos errores se acumulan. `BigDecimal` es exacto y en la base se guarda como `DECIMAL(12,2)`, con un máximo de 2 decimales validado en la API y en la entidad.
- **`Long` para los IDs, en lugar de `int`.** Es el tipo habitual para claves en JPA (`BIGINT` en MySQL). Al ser un objeto, el `id` es `null` hasta que la entidad se guarda.
- **DTOs en lugar de exponer las entidades.** La API recibe y devuelve records. Así el cliente no puede mandar un `id` ni campos internos, y el formato del JSON no depende de las tablas.
- **Validación en varias capas:**
  - Bean Validation (`@NotBlank`, `@Positive`, `@Digits`, etc.) controla los datos de entrada.
  - Las entidades protegen sus invariantes.
  - La base tiene restricciones `CHECK`, `UNIQUE` y claves foráneas como última barrera.
- **Manejo de errores centralizado.** Un `@RestControllerAdvice` traduce las excepciones a respuestas HTTP. Las excepciones de negocio están organizadas por tipo: las de "no encontrado" responden 404, las de "conflicto" responden 409 y el resto de las de negocio, 400.
- **Pedidos en una sola transacción.** Si un producto no existe o no tiene stock suficiente, no se descuenta stock de ningún producto del pedido.
- **Concurrencia en el stock.**
  - Al crear o cancelar un pedido, las filas de los productos se bloquean (`SELECT ... FOR UPDATE`) en orden por ID. Así dos pedidos simultáneos no venden el mismo stock y no se bloquean entre sí (deadlock).
  - Además, `Producto` tiene un control de versión (`@Version`).
- **Precio unitario en cada línea del pedido.** Si el precio del producto cambia después, el pedido conserva su total original.
- **Nombres únicos sin distinguir mayúsculas ni acentos.** Las tablas usan `utf8mb4` con la intercalación (collation) `utf8mb4_0900_ai_ci`, así "Teclado" y "teclado" cuentan como el mismo producto.
- **Consultas eficientes.**
  - `@EntityGraph` trae las relaciones necesarias en una sola consulta, en lugar de una consulta extra por cada producto.
  - `spring.jpa.open-in-view=false` mantiene el acceso a la base dentro de la capa de servicio.
- **Autenticación sin estado con JWT.** El servidor no guarda sesiones: el token va firmado (HMAC-SHA) y lleva el email, el rol y el vencimiento, así que cualquier modificación lo invalida. Por cada petición se verifica la firma y que el usuario siga existiendo. La protección CSRF está desactivada porque el token viaja en un header y no en una cookie.
- **Contraseñas con BCrypt.** En la base se guarda solo el hash, nunca la contraseña.
- **Permisos en dos niveles.** La configuración de seguridad decide por ruta y por rol (por ejemplo, solo el ADMIN modifica productos). La pertenencia de los pedidos la controla el servicio, porque necesita consultar la base. A un pedido ajeno responde 404 y no 403, para no revelar que existe.
- **Errores de seguridad con el mismo formato.** Los 401 y 403 también responden Problem Details, y un 401 aclara si el token venció o no es válido.
- **Sesión del front en `localStorage`.** Así se mantiene al recargar la página. Como contrapartida, todo texto que llega de la API se escapa antes de mostrarse, para que no se pueda inyectar código.
- **Configuración externa.** La conexión a la base, los orígenes de CORS, la publicación de Swagger (`SWAGGER_HABILITADO`), la clave y la duración de los tokens y el administrador inicial se pueden cambiar con variables de entorno, sin modificar el código.
- **Documentación generada a partir del código.** Swagger se arma a partir de los controllers y los DTOs, así que no queda desactualizada. Las anotaciones agregan descripciones, ejemplos y los códigos de error de cada endpoint, con el formato Problem Details.
- **Lombok** genera getters, constructores y `toString`. En las entidades no se usa `@Data`, para no generar setters sin validación ni `equals`/`hashCode` inadecuados para JPA.

## Autor

Tomás Takahashi - [GitHub](https://github.com/TomasTakahashi)
