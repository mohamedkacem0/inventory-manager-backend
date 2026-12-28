# Inventory Manager - Backend

API REST para gestión de inventario (productos y categorías), con autenticación JWT y descripciones de producto generadas con IA (Gemini).

Portfolio: https://mohamed-hadj-kacem.vercel.app

## Demo en vivo
- Frontend: https://inventory-manager-frontend-three.vercel.app
- API: https://inventory-manager-backend-42lq.onrender.com

El servidor de Render se apaga cuando nadie lo usa, así que la primera petición puede tardar unos 2 minutos.

## Tecnologías
- Java 21 + Spring Boot
- Spring Security + JWT
- Spring Data JPA + PostgreSQL
- Docker
- Desplegado en Render

## Funcionalidades
- Registro e inicio de sesión con contraseñas encriptadas (BCrypt)
- Autenticación stateless mediante JWT (el token dura 7 días)
- Crear, listar y borrar categorías (al borrar una, sus productos se quedan sin categoría)
- CRUD de productos, con relación a categoría
- Filtrado de productos por categoría y por stock bajo, por separado o a la vez
- Validación de datos, con mensajes de error claros
- Inventario compartido: todos los usuarios ven y gestionan los mismos productos y categorías
- Rutas protegidas mediante filtro de seguridad personalizado
- Generación de descripciones de producto con la API de Gemini

## Endpoints principales

| Método | Ruta | Descripción | Auth |
|--------|------|-------------|------|
| POST | /api/auth/register | Registrar usuario | No |
| POST | /api/auth/login | Iniciar sesión | No |
| GET | /api/categorias | Listar categorías | Sí |
| POST | /api/categorias | Crear categoría | Sí |
| DELETE | /api/categorias/:id | Borrar categoría | Sí |
| GET | /api/productos | Listar productos (filtros: categoriaId, stockMenorQue) | Sí |
| POST | /api/productos | Crear producto | Sí |
| PUT | /api/productos/:id | Actualizar producto | Sí |
| DELETE | /api/productos/:id | Borrar producto | Sí |
| POST | /api/productos/descripcion | Generar una descripción con IA (Gemini) | Sí |

### Crear o actualizar un producto

```json
{
  "nombre": "Teclado mecánico",
  "descripcion": "Texto opcional",
  "stock": 4,
  "precio": 45,
  "categoria": { "id": 1 }
}
```

- `nombre`, `stock` y `precio` son obligatorios. El stock y el precio no pueden ser negativos.
- `nombre` y `descripcion` admiten 255 caracteres como máximo.
- `POST` siempre crea un producto nuevo, aunque se envíe un `id`.
- `PUT` sustituye todos los datos: si no se envía `categoria`, el producto se queda sin categoría.

### Errores

| Código | Motivo |
|--------|--------|
| 400 | Datos incorrectos o login fallido. Las validaciones devuelven `{ "error": "mensaje" }` |
| 401 | Falta el token, o es incorrecto o ha caducado |
| 404 | El producto o la categoría no existe |

## Descripciones con IA

`POST /api/productos/descripcion`

```json
{ "nombre": "Teclado mecánico" }
```

Respuesta:

```json
{ "descripcion": "..." }
```

Cómo funciona:
1. La API comprueba el token JWT y valida el nombre (máximo 100 caracteres).
2. Añade las instrucciones y la clave, y llama a Gemini. La clave solo está en el servidor.
3. Extrae el texto de la respuesta (paso `model_output`), lo limita a 255 caracteres y lo devuelve.

Límite: 10 peticiones al día por usuario y 50 en total. El contador está en memoria, así que se reinicia con el servidor.

| Código | Motivo |
|--------|--------|
| 400 | Nombre vacío o demasiado largo |
| 429 | Límite diario alcanzado |
| 502 | Gemini ha fallado o no ha respondido |
| 503 | Falta `GEMINI_API_KEY` |

## Variables de entorno

| Variable | Para qué | Por defecto |
|----------|----------|-------------|
| `DATABASE_URL` | URL JDBC de PostgreSQL | `jdbc:postgresql://localhost:5432/inventory_manager` |
| `DATABASE_USERNAME` | Usuario de la base de datos | `postgres` |
| `DATABASE_PASSWORD` | Contraseña de la base de datos | `postgres` |
| `JWT_SECRET` | Clave para firmar los tokens (mínimo 32 caracteres) | Aleatoria en cada arranque |
| `GEMINI_API_KEY` | Clave de la API de Gemini | Vacía (la IA queda desactivada) |
| `GEMINI_MODEL` | Modelo de Gemini | `gemini-3.5-flash` |
| `PORT` | Puerto del servidor | `8080` |

## Instalación local

Necesitas Java 21, Maven y PostgreSQL.

```bash
git clone https://github.com/mohamedkacem0/inventory-manager-backend.git
cd inventory-manager-backend
```

Crea la base de datos en PostgreSQL:
```sql
CREATE DATABASE inventory_manager;
```

Ejecuta:
```bash
mvn spring-boot:run
```

La app arranca en `http://localhost:8080`, usando por defecto una conexión local a PostgreSQL (usuario `postgres`, ajustable en `application.properties`).

## Tests

Necesitan PostgreSQL en marcha, con la base de datos `inventory_manager` creada:

```bash
mvn test
```

`ApiErrorsTests` llama a la API por HTTP y comprueba los códigos de error, las validaciones y los filtros. Al terminar borra los datos que crea.

## Docker

```bash
docker build -t inventory-manager-backend .
docker run -p 8080:8080 \
  -e DATABASE_URL=jdbc:postgresql://host.docker.internal:5432/inventory_manager \
  -e DATABASE_USERNAME=postgres \
  -e DATABASE_PASSWORD=tu_contraseña \
  -e GEMINI_API_KEY=tu_clave \
  inventory-manager-backend
```

En Linux, añade `--add-host=host.docker.internal:host-gateway` al comando.
