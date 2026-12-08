# Sonido Vivo — Backend

API REST de la tienda Sonido Vivo para DSY1104 Desarrollo Fullstack II (Duoc UC), caso Forma B, implementada con arquitectura de microservicios.

- **Repositorio Backend (este repo):** https://github.com/OscarInaipil/Tienda_Sonido_Vivo_Backend
- **Repositorio Frontend:** https://github.com/IgnacioVilchesTapia/Tienda_Sonido_Vivo

## Integrantes

- Oscar Inaipil
- Ignacio Vilches
- Diego Saavedra

## Tecnologías

- Java 21
- Spring Boot 4.1.2 (Web MVC, WebFlux, Data JPA, Validation, Security, RestClient)
- Spring Cloud 2025.1.3 (Netflix Eureka Server/Client, Spring Cloud Gateway Server WebFlux, LoadBalancer)
- Lombok
- JWT con jjwt 0.12.6 (token de acceso de 30 minutos y refresh token de 7 días)
- MySQL 8.4
- Swagger / OpenAPI con springdoc-openapi 3.2.0 (documentación unificada en el API Gateway)
- Docker y Docker Compose

## Arquitectura de microservicios

| Módulo | Puerto | Base de datos | Responsabilidad |
| --- | --- | --- | --- |
| `common-lib` | — | — | Utilidades compartidas (`JwtBaseService`, `JwtStatelessFilter`, `RespuestaSeguridadUtil`, excepciones base y `ErrorRespuesta`) |
| `eureka-server` | `8761` | — | Registro y descubrimiento de servicios (`http://localhost:8761`) |
| `api-gateway` | `8080` | — | Punto de entrada único, enrutamiento a microservicios, CORS y Swagger UI unificado |
| `ms-auth` | `8081` | `tienda_auth` | Autenticación JWT, registro, refresh token, perfil y administración de usuarios |
| `ms-catalogo` | `8082` | `tienda_catalogo` | Catálogo de productos (`/api/v1` y `/api/v2`), categorías, stock crítico y control de stock |
| `ms-ventas` | `8083` | `tienda_ventas` | Boletas, cálculo de cupones/despacho, comunicación HTTP `@LoadBalanced` con `ms-auth` y `ms-catalogo`, y reportes |

## Qué tiene hoy

- **Catálogo (`ms-catalogo`):** CRUD de productos y categorías en `/api/v1` y catálogo paginado en `/api/v2/productos`. `data.sql` carga las 10 categorías y los 51 productos iniciales al iniciar (si un producto base se borra, vuelve a aparecer al reiniciar).
- **Seguridad y usuarios (`ms-auth` + `common-lib`):** login, registro, refresh token, actualización de perfil propio y CRUD de usuarios para `ADMIN`. Contraseñas guardadas con BCrypt; RUN validado con dígito verificador y correos `@duoc.cl`, `@profesor.duoc.cl` o `@gmail.com`.
- **Ventas y reportes (`ms-ventas`):** registro de compras con descuento de stock en `ms-catalogo`, consulta de datos de usuario en `ms-auth`, cupones (`SONIDOVIVO10` 10% y `MUSICO5` 5%), despacho ($4.990, gratis sobre $150.000), anulación con restauración de stock y reportes operativos (`ADMIN`).
- **Tolerancia a fallos:** si `ms-auth` o `ms-catalogo` no están disponibles durante una operación en `ms-ventas`, el servicio responde con HTTP `503` y el resto de microservicios continúa operando a través de `api-gateway`.
- **Errores en JSON:** formato uniforme `status`, `error`, `mensaje`, `ruta` (incluyendo `401`, `403`, `404`, `409` y `503`).
- **Pruebas automatizadas:** suite multi-módulo con pruebas unitarias, de dominio, clientes REST (`MockRestServiceServer`), controladores (`MockMvc`), contexto H2 y rutas de `api-gateway`.

## Seguridad

- El login devuelve `token` y `refreshToken`. Las rutas protegidas se llaman con el header `Authorization: Bearer <token>`.
- El token lleva el correo (`sub`), el `rol` y el vencimiento (`exp`).
- Cuando el token vence, `POST /api/v1/auth/refresh` con el `refreshToken` entrega uno nuevo sin pedir la contraseña.
- Sin token o con un token vencido la API responde `401`; con un rol que no corresponde, `403`.
- Lectura del catálogo pública; crear, editar y borrar productos o categorías solo `ADMIN`; ver stock crítico `ADMIN` y `VENDEDOR`.
- En Swagger UI, el botón **Authorize** recibe el token para probar las rutas protegidas.

Usuarios de prueba (se crean solos al iniciar `ms-auth` si no existen):

| Rol | Correo | Contraseña |
| --- | --- | --- |
| ADMIN | `c.pizarro@duoc.cl` | `admin123` |
| VENDEDOR | `d.rojas@duoc.cl` | `vende123` |
| VENDEDOR | `m.contreras@profesor.duoc.cl` | `vende123` |
| CLIENTE | `fsoto2000@gmail.com` | `cliente123` |

La clave con que se firman los tokens se lee de la variable `JWT_SECRETO` (mínimo 32 caracteres); si no está definida, se usa la clave de desarrollo configurada por defecto.

## Endpoints (a través de `api-gateway` en `:8080`)

| Servicio | Método | Ruta | Descripción |
| --- | --- | --- | --- |
| `ms-auth` | POST | `/api/v1/auth/login` | Inicia sesión (público) |
| `ms-auth` | POST | `/api/v1/auth/registro` | Registra un cliente (público) |
| `ms-auth` | POST | `/api/v1/auth/refresh` | Renueva el token con refresh token (público) |
| `ms-auth` | GET | `/api/v1/auth/me` | Datos del usuario autenticado |
| `ms-auth` | GET | `/api/v1/usuarios` | Lista usuarios (`ADMIN`) |
| `ms-auth` | GET | `/api/v1/usuarios/{run}` | Detalle de un usuario (`ADMIN`) |
| `ms-auth` | POST | `/api/v1/usuarios` | Crea un usuario con cualquier rol (`ADMIN`) |
| `ms-auth` | PUT | `/api/v1/usuarios/{run}` | Actualiza un usuario (`ADMIN`) |
| `ms-auth` | PUT | `/api/v1/usuarios/me` | Actualiza el perfil propio |
| `ms-auth` | DELETE | `/api/v1/usuarios/{run}` | Elimina un usuario (`ADMIN`) |
| `ms-catalogo` | GET | `/api/v1/estado` | Comprueba que `ms-catalogo` y la BD responden |
| `ms-catalogo` | GET | `/api/v1/productos?categoria=&q=` | Lista productos, con filtros opcionales |
| `ms-catalogo` | GET | `/api/v1/productos/{codigo}` | Detalle de un producto |
| `ms-catalogo` | GET | `/api/v1/productos/ofertas` | Productos con descuento |
| `ms-catalogo` | GET | `/api/v1/productos/criticos` | Productos con stock crítico (`ADMIN`, `VENDEDOR`) |
| `ms-catalogo` | POST | `/api/v1/productos` | Crea un producto (`ADMIN`) |
| `ms-catalogo` | PUT | `/api/v1/productos/{codigo}` | Actualiza un producto (`ADMIN`) |
| `ms-catalogo` | DELETE | `/api/v1/productos/{codigo}` | Elimina un producto (`ADMIN`) |
| `ms-catalogo` | GET | `/api/v2/productos?pagina=0&limite=10` | Lista productos paginados (v2 pública) |
| `ms-catalogo` | GET | `/api/v1/categorias` | Lista categorías |
| `ms-catalogo` | GET | `/api/v1/categorias/{id}` | Detalle de una categoría |
| `ms-catalogo` | POST | `/api/v1/categorias` | Crea una categoría (`ADMIN`) |
| `ms-catalogo` | PUT | `/api/v1/categorias/{id}` | Cambia el nombre de una categoría (`ADMIN`) |
| `ms-catalogo` | DELETE | `/api/v1/categorias/{id}` | Elimina una categoría (`ADMIN`, `409` si tiene productos) |
| `ms-ventas` | POST | `/api/v1/boletas` | Registra una compra con boleta |
| `ms-ventas` | GET | `/api/v1/boletas` | Lista todas las boletas (`ADMIN`, `VENDEDOR`) |
| `ms-ventas` | GET | `/api/v1/boletas/mis-compras` | Boletas del usuario autenticado (`CLIENTE`) |
| `ms-ventas` | GET | `/api/v1/boletas/{numero}` | Detalle de una boleta (`ADMIN`, `VENDEDOR`, o `CLIENTE` dueño) |
| `ms-ventas` | PUT | `/api/v1/boletas/{numero}/estado` | Cambia el estado de la boleta (`ADMIN`) |
| `ms-ventas` | DELETE | `/api/v1/boletas/{numero}` | Anula la boleta y restaura el stock (`ADMIN`) |
| `ms-ventas` | GET | `/api/v1/reportes` | Resumen de ventas e inventario (`ADMIN`) |

URLs de monitoreo y documentación:

- **Swagger UI unificado:** `http://localhost:8080/swagger-ui.html` (permite seleccionar `ms-auth`, `ms-catalogo` y `ms-ventas`)
- **Eureka Dashboard:** `http://localhost:8761`

## Cómo compilar y ejecutar pruebas

Desde la raíz del repositorio:

```powershell
.\mvnw.cmd test
```

En Linux/macOS: `./mvnw test`. Ejecuta la compilación y los tests de los 6 módulos (`common-lib`, `eureka-server`, `ms-auth`, `ms-catalogo`, `ms-ventas`, `api-gateway`).

## Cómo levantarlo en local

Con MySQL encendido en el puerto `3306` (por defecto usuario `root` sin clave en la configuración local; las bases `tienda_auth`, `tienda_catalogo` y `tienda_ventas` se crean automáticamente al iniciar cada servicio):

1. Levantar primero `eureka-server` (`:8761`):
   ```powershell
   .\mvnw.cmd -pl eureka-server spring-boot:run
   ```
2. Levantar los microservicios de negocio (en terminales separadas o desde el IDE):
   ```powershell
   .\mvnw.cmd -pl ms-auth spring-boot:run
   .\mvnw.cmd -pl ms-catalogo spring-boot:run
   .\mvnw.cmd -pl ms-ventas spring-boot:run
   ```
3. Levantar `api-gateway` (`:8080`):
   ```powershell
   .\mvnw.cmd -pl api-gateway spring-boot:run
   ```

Con el frontend en desarrollo (`npm run dev` en el repositorio `Tienda_Sonido_Vivo`), Vite reenvía `/api` a `http://localhost:8080`.

## Cómo levantarlo con Docker Compose

Para construir y levantar MySQL `8.4`, `eureka-server`, `ms-auth`, `ms-catalogo`, `ms-ventas` y `api-gateway`:

```powershell
docker compose -f deploy/docker-compose.yml up -d --build
```

Para levantar además el contenedor del frontend (puerto `80`, ubicado por defecto en `../../Frontend Tienda Vivo/Tienda_Sonido_Vivo` o configurable mediante `FRONTEND_DIR`):

```powershell
docker compose -f deploy/docker-compose.yml --profile frontend up -d --build
```

Servicios disponibles:

- API Gateway: `http://localhost:8080`
- Swagger UI unificado: `http://localhost:8080/swagger-ui.html`
- Eureka Dashboard: `http://localhost:8761`
- Microservicios directos: `ms-auth` (`8081`), `ms-catalogo` (`8082`), `ms-ventas` (`8083`)
- Frontend (con `--profile frontend`): `http://localhost`

## Módulos y carpetas

- `common-lib`: librería compartida de seguridad JWT, validaciones y manejo base de excepciones
- `eureka-server`: servidor de registro y descubrimiento de servicios
- `api-gateway`: gateway reactivo con enrutamiento, CORS y agregación de OpenAPI
- `ms-auth`: microservicio de autenticación y gestión de usuarios
- `ms-catalogo`: microservicio de productos, categorías y stock
- `ms-ventas`: microservicio de boletas, compras y reportes
- `deploy`: `docker-compose.yml` para orquestar MySQL y los microservicios
