<div align="center">

# 🛒 ByteBazar API

**Una API REST para gestionar un bazar: productos, clientes y ventas.**
Trabajo Práctico Final Integrador — Curso de APIs con Spring Boot de *Todo Code*.

<br>

![Java](https://img.shields.io/badge/Java-17-orange?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1.0-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1?style=for-the-badge&logo=mysql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?style=for-the-badge&logo=docker&logoColor=white)
![Swagger](https://img.shields.io/badge/Swagger-UI-85EA2D?style=for-the-badge&logo=swagger&logoColor=black)

</div>

---

## ✨ ¿Qué hace?

Un bazar necesita tres cosas: saber **qué vende**, **a quién** y **cuánto facturó**. Esta API resuelve las tres.

| | |
|---|---|
| 📦 **Productos** | ABM completo + alerta de faltante de stock |
| 👥 **Clientes** | ABM completo con DNI único y validado |
| 🧾 **Ventas** | Registro con descuento automático de stock, total calculado en el servidor y consultas de facturación |

Y además, cosas que el enunciado no pedía pero que una API que sale a internet necesita:

🔐 **API Key** en las escrituras · 🚦 **Rate limiting** por IP · 🌐 **CORS** configurable · 📖 **Swagger UI** · ⚠️ **Errores uniformes** sin filtrar stacktraces

---

## 🚀 Arrancarlo en 3 pasos

### Opción A — Docker (todo incluido, incluso la base) 🐳

```bash
# 1. Configurá tus variables
cp Bazar/.env.example Bazar/.env     # y editá API_KEY

# 2. Compilá el .jar (el Dockerfile lo copia ya construido)
cd Bazar && ./mvnw clean package && cd ..

# 3. Levantá todo
docker compose up --build
```

> La app queda en `localhost:8080` y MySQL en `localhost:3307`.

### Opción B — Local con tu propio MySQL ☕

```bash
cd Bazar
cp .env.example .env      # completá DB_PASSWORD y API_KEY
./mvnw spring-boot:run
```

<div align="center">

### 👉 [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)

*Ahí está todo documentado y se puede probar sin escribir una sola línea de código.*

</div>

---

## 🗺️ Los endpoints

<table>
<tr><td>

### 📦 Productos `/productos`

| Método | Ruta | Qué hace |
|:---|:---|:---|
| `GET` | `/productos` | Lista todos |
| `GET` | `/productos/{codigo}` | Busca uno |
| 🔥 `GET` | `/productos/falta_stock` | **Los que tienen menos de 5 unidades** |
| `POST` | `/productos` | Crea |
| `PUT` | `/productos/{codigo}` | Edita |
| `DELETE` | `/productos/{codigo}` | Elimina |

</td></tr>
<tr><td>

### 👥 Clientes `/clientes`

| Método | Ruta | Qué hace |
|:---|:---|:---|
| `GET` | `/clientes` | Lista todos |
| `GET` | `/clientes/{id}` | Busca uno |
| `POST` | `/clientes` | Crea (DNI de 7-8 dígitos, único) |
| `PUT` | `/clientes/{id}` | Edita |
| `DELETE` | `/clientes/{id}` | Elimina (si no tiene ventas) |

</td></tr>
<tr><td>

### 🧾 Ventas `/ventas`

| Método | Ruta | Qué hace |
|:---|:---|:---|
| `GET` | `/ventas` | Lista todas, con detalle |
| `GET` | `/ventas/{codigo}` | Busca una *(sólo números)* |
| 📅 `GET` | `/ventas/2026-07-26` | **Recaudación y cantidad de ventas de ese día** |
| 🏆 `GET` | `/ventas/mayor_venta` | **La venta más grande** |
| `GET` | `/ventas/productos/{codigo}` | Los productos de una venta |
| `POST` | `/ventas` | Registra (descuenta stock) |
| `PUT` | `/ventas/{codigo}` | Edita (repone y vuelve a descontar) |
| `DELETE` | `/ventas/{codigo}` | Elimina (devuelve el stock) |

</td></tr>
</table>

> 💡 **Detalle lindo:** `/ventas/{codigo}` y `/ventas/{fecha}` viven en la misma ruta. Se distinguen por regex — `\d+` para el id, `\d{4}-\d{2}-\d{2}` para la fecha — así que Spring nunca se confunde.

---

## 🎬 Probalo

<details open>
<summary><b>Crear un producto</b></summary>

```bash
curl -X POST http://localhost:8080/productos \
  -H "Content-Type: application/json" \
  -H "X-API-KEY: tu_api_key" \
  -d '{
        "nombre": "Taza de cerámica",
        "marca": "Bazar Norte",
        "costo": 4500.00,
        "cantidadDisponible": 20
      }'
```
</details>

<details>
<summary><b>Registrar una venta</b></summary>

```bash
curl -X POST http://localhost:8080/ventas \
  -H "Content-Type: application/json" \
  -H "X-API-KEY: tu_api_key" \
  -d '{
        "fechaVenta": "2026-07-26",
        "idCliente": 1,
        "items": [
          { "codigoProducto": 1, "cantidad": 3 },
          { "codigoProducto": 5, "cantidad": 1 }
        ]
      }'
```

> ⚠️ Fijate que **no se manda el total**: lo calcula el servidor sumando `costo × cantidad`. Si lo recibiera del cliente, cualquiera podría comprar $50.000 de mercadería por $1.
</details>

<details>
<summary><b>Consultar sin API Key (las lecturas son públicas)</b></summary>

```bash
curl http://localhost:8080/productos/falta_stock
curl http://localhost:8080/ventas/mayor_venta
curl http://localhost:8080/ventas/2026-07-26
```
</details>

<details>
<summary><b>Cuando algo sale mal</b></summary>

Todos los errores devuelven el mismo formato, sin stacktraces ni nombres de tablas:

```json
{
  "timestamp": "2026-07-26T18:30:12.482",
  "status": 409,
  "error": "Conflict",
  "mensaje": "Stock insuficiente para el producto 'Taza de cerámica'",
  "path": "/ventas"
}
```

Y en las validaciones, campo por campo:

```json
{
  "status": 400,
  "error": "Bad Request",
  "mensaje": "Hay errores de validación",
  "path": "/clientes",
  "errores": {
    "dni": "El DNI debe tener entre 7 y 8 dígitos, sin puntos ni letras"
  }
}
```
</details>

---

## 🏗️ Cómo está armado

```mermaid
flowchart TD
    A["🌐 Cliente HTTP"] --> B["🚦 RateLimitFilter<br/><i>token bucket por IP</i>"]
    B --> C["🔐 ApiKeyFilter<br/><i>X-API-KEY en escrituras</i>"]
    C --> D["🎮 Controller<br/><i>@Valid + DTOs</i>"]
    D --> E["⚙️ Service<br/><i>reglas de negocio</i>"]
    E --> F["🗄️ Repository<br/><i>Spring Data JPA</i>"]
    F --> G[("🐬 MySQL")]
    D -.errores.-> H["⚠️ GlobalExceptionHandler<br/><i>ApiError uniforme</i>"]
    E -.errores.-> H
```

Arquitectura en capas clásica, con **DTOs de entrada y de salida separados de las entidades** (el cliente nunca ve ni toca el modelo de la base) y **mappers** haciendo la traducción.

```
Bazar/src/main/java/com/proyect/Bazar/
├── config/        CORS · OpenAPI · registro de filtros
├── controller/    3 controllers REST, documentados con anotaciones OpenAPI
├── dto/           records de entrada/salida por dominio
├── entity/        Cliente · Producto · Venta · VentaDetalle
├── exception/     ApiError · BusinessException · handler global
├── mapper/        entidad ⇄ DTO
├── repository/    Spring Data JPA
├── security/      ApiKeyFilter · RateLimitFilter · JsonErrorWriter
└── service/       interfaces + impl con la lógica real
```

---

## 🔧 Configuración

Todo se maneja por variables de entorno en `Bazar/.env` (que **no se versiona** — está el `.env.example` como plantilla).

| Variable | Default | Para qué |
|:---|:---|:---|
| `DB_URL` · `DB_USERNAME` · `DB_PASSWORD` | — | Conexión a MySQL |
| `API_KEY` | *(dev)* | Clave de escritura. **Mínimo 16 caracteres o la app no arranca** |
| `FRONTEND_URL` | `http://localhost:5173` | Origen habilitado por CORS (varios, separados por coma) |
| `JPA_DDL_AUTO` | `update` | En producción conviene `validate` |
| `JPA_SHOW_SQL` | `false` | Prendelo sólo en local |
| `RATE_LIMIT_READ` | `60` | GET por IP y período |
| `RATE_LIMIT_WRITE` | `10` | POST/PUT/DELETE por IP y período |
| `RATE_LIMIT_PERIOD` | `1m` | Ventana (`30s`, `1m`, `1h`) |
| `TRUST_PROXY_HEADERS` | `false` | `true` sólo si hay un proxy adelante |

<details>
<summary>🎲 Generar una API Key aleatoria</summary>

**PowerShell:**
```powershell
[Convert]::ToBase64String((1..32 | % { Get-Random -Max 256 }))
```

**Bash:**
```bash
openssl rand -base64 32
```
</details>

---

## 🧰 Stack

<div align="center">

| Capa | Herramienta |
|:---|:---|
| 🍃 Framework | Spring Boot 4.1.0 (Web MVC · Data JPA · Validation) |
| ☕ Lenguaje | Java 17 |
| 🐬 Base de datos | MySQL 8.0 |
| 📖 Documentación | springdoc-openapi 3.0.3 (Swagger UI) |
| 🚦 Rate limiting | Bucket4j 8.14 + Caffeine |
| 🍬 Boilerplate | Lombok |
| 📦 Build & deploy | Maven Wrapper · Docker Compose |

</div>

---

## 🛡️ Decisiones de seguridad

> Esto es una API de portfolio: **las lecturas son públicas** para que cualquiera pueda mirar, pero **nadie puede ensuciar los datos**.

- 🔑 **API Key en `X-API-KEY`** para `POST` / `PUT` / `PATCH` / `DELETE`. Comparación con `MessageDigest.isEqual` para no filtrar información por *timing*.
- 🚦 **Rate limit por IP** en un `Filter`, antes del `DispatcherServlet` — así frena incluso los 404, antes de que Jackson deserialice nada.
- 🤐 **Errores sin filtraciones**: `include-message=never`, sin stacktraces, sin nombres de constraints ni de tablas en las respuestas.
- 🧮 **Los datos derivados no se aceptan desde afuera**: el `total` de una venta se calcula, no se recibe.
- ✈️ **OPTIONS pasa libre**: es el preflight de CORS, y el navegador lo manda sin el header. Rechazarlo rompería el frontend con un falso error de CORS.

---

## 🧪 Tests

```bash
cd Bazar && ./mvnw test
```

---

<div align="center">

Hecho con ☕ y bastante `docker compose down -v` por **[Elias Chanquia](https://github.com/chanquiaelias8)**

*Trabajo Práctico Final Integrador · Curso de APIs con Spring Boot · Todo Code*

</div>
