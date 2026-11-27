# Gestión de Proyectos y Empleados · API GraphQL

Servicio web para registrar proyectos, asignarles empleados y consultar los proyectos de un empleado.

**Tecnologías:** Java 21, Spring Boot 4, Spring for GraphQL, Spring Data JPA, PostgreSQL (Supabase),
Redis (caché), Docker, Prometheus, Grafana, Loki y Tempo (observabilidad).

| Requisito del enunciado | Dónde está |
|---|---|
| Query de proyectos por cédula y mutation de registro | [schema.graphqls](src/main/resources/graphql/schema.graphqls) |
| Base de datos relacional Proyecto–Empleado | [migraciones de Supabase](supabase/migrations) · [modelo](#base-de-datos) |
| Respuestas JSON y documentación (GraphiQL) | `/graphql` y `/graphiql` |
| Paginación | `proyectosPorEmpleado(cedula, pagina, tamano)` y `proyectos(pagina, tamano)` |
| Caché local con Redis | [CacheConfig.java](src/main/java/com/equipo7/ParcialPractico/cache/CacheConfig.java) |
| Contenedores Docker | [Dockerfile](Dockerfile) · [docker-compose.yml](docker-compose.yml) |
| Observabilidad (métricas, logs, trazas) | [observabilidad/](observabilidad) |
| Diagramas de arquitectura (C4 y despliegue) | [docs/arquitectura](docs/arquitectura) |
| Evidencias de pruebas | [docs/evidencias](docs/evidencias) · [observabilidad](docs/evidencias/observabilidad) |
| Frontend (opcional) | [frontend/index.html](frontend/index.html) |

## Ejecución con Docker

Requisito: Docker Desktop. Todo el sistema se levanta con un solo comando.

**Opción A · Supabase en la nube**

1. Copie `.env.example` como `.env` y complete `DB_URL`, `DB_USER` y `DB_PASSWORD` con los datos del
   *Session pooler* (Dashboard → **Connect** → **Session pooler**). La conexión directa de Supabase
   solo funciona por IPv6, por eso se usa el pooler. El archivo `.env` no se sube a GitHub.
2. Cree las tablas en Supabase: en **SQL Editor** ejecute los scripts de
   [`supabase/migrations`](supabase/migrations) en orden (o `supabase db push` con la CLI).
3. Levante el sistema:

```bash
docker compose up -d --build
```

**Opción B · PostgreSQL local** (sin cuenta de Supabase; crea las tablas automáticamente)

```bash
docker compose --profile local up -d --build
```

| Servicio | URL |
|---|---|
| Endpoint GraphQL (POST, JSON) | http://localhost:8080/graphql |
| GraphiQL (documentación y pruebas) | http://localhost:8080/graphiql |
| Frontend | http://localhost:5173 |
| Grafana (dashboard "Proyectos GraphQL · Equipo 7"; admin/admin) | http://localhost:3000 |
| Prometheus | http://localhost:9090 |
| Salud del servicio (BD y Redis) | http://localhost:8080/actuator/health |
| Métricas en formato Prometheus | http://localhost:8080/actuator/prometheus |

### Ejecución sin Docker (desarrollo)

```bash
docker compose --profile local up -d db redis   # base de datos y Redis
./mvnw spring-boot:run                          # Windows: mvnw.cmd spring-boot:run
```

| Recurso | URL |
|---|---|
| Endpoint GraphQL (POST, JSON) | http://localhost:8080/graphql |
| GraphiQL (documentación y pruebas) | http://localhost:8080/graphiql |
| Esquema en texto | http://localhost:8080/graphql/schema |

## Base de datos

```mermaid
erDiagram
    EMPLEADO ||--o{ ASIGNACION : participa
    PROYECTO ||--|{ ASIGNACION : tiene
    EMPLEADO {
        bigint id PK
        varchar cedula UK
        varchar nombre
        varchar apellido
    }
    PROYECTO {
        bigint id PK
        varchar nombre
        varchar descripcion
        date fecha_inicio
        date fecha_fin
        varchar estado "ACTIVO o INACTIVO"
    }
    ASIGNACION {
        bigint id PK
        bigint proyecto_id FK
        bigint empleado_id FK
        varchar rol
    }
```

La relación es de muchos a muchos. El **rol** está en `asignacion` porque una persona puede tener
roles distintos en proyectos distintos. Una restricción única impide asignarla dos veces al mismo proyecto.
Script: [`supabase/migrations/20261127150000_proyectos_empleados.sql`](supabase/migrations/20261127150000_proyectos_empleados.sql).

## Esquema GraphQL

Definido y documentado en [`schema.graphqls`](src/main/resources/graphql/schema.graphqls).
Las descripciones aparecen en el explorador de documentación de GraphiQL.

## Operaciones

### Mutation `registrarProyecto`

```graphql
mutation {
  registrarProyecto(input: {
    nombre: "Portal de clientes"
    descripcion: "Portal web de autoservicio"
    fechaInicio: "2026-02-02"
    fechaFin: "2026-08-31"
    estado: ACTIVO
    empleados: [
      { nombre: "Ana", apellido: "Gómez", cedula: "1017000001", rol: "Líder técnica" }
      { nombre: "Carlos", apellido: "Ruiz", cedula: "1017000002", rol: "Desarrollador backend" }
    ]
  }) {
    id
    nombre
    asignaciones { rol empleado { cedula nombre apellido } }
  }
}
```

### Query `proyectosPorEmpleado` (paginada)

```graphql
query {
  proyectosPorEmpleado(cedula: "1017000001", pagina: 0, tamano: 10) {
    contenido {
      nombre
      descripcion
      fechaInicio
      fechaFin
      estado
      asignaciones { rol empleado { cedula nombre apellido } }
    }
    pagina
    tamano
    totalElementos
    totalPaginas
    tieneSiguiente
    tieneAnterior
  }
}
```

`asignaciones` incluye todo el equipo de cada proyecto, no solo el empleado consultado.

### Query `proyectos` (paginada)

```graphql
query {
  proyectos(pagina: 0, tamano: 5) {
    contenido { id nombre estado }
    totalElementos
    totalPaginas
  }
}
```

### Desde la terminal

```bash
curl -s http://localhost:8080/graphql -H 'Content-Type: application/json'   -d '{"query":"{ proyectosPorEmpleado(cedula: \"1017000001\") { totalElementos contenido { nombre estado } } }"}'
```

## Paginación

- `pagina` empieza en 0 (por defecto 0) y `tamano` va de 1 a 50 (por defecto 10).
- La respuesta `ProyectoPagina` trae `contenido`, `totalElementos`, `totalPaginas`, `tieneSiguiente` y `tieneAnterior`.
- Se pagina **en la base de datos** en dos pasos: primero una página de IDs (`LIMIT/OFFSET`) y luego los
  proyectos de esa página con su equipo (`join fetch`). Así se evita que Hibernate pagine en memoria.

## Caché con Redis

| Caché | Clave | Se invalida |
|---|---|---|
| `proyectosPorEmpleado` | `proyectosPorEmpleado::<cedula>:<pagina>:<tamano>` | al registrar un proyecto |
| `proyectos` | `proyectos::<pagina>:<tamano>` | al registrar un proyecto |

- Los valores se guardan como JSON legible y expiran a los 10 minutos (`CACHE_TTL`).
- `registrarProyecto` vacía ambas cachés **solo si la transacción se confirma** (`transactionAware`).
- Cada fallo de caché queda en el log (`Cache miss: consultando la base de datos...`). Las estadísticas
  de aciertos y fallos se publican en Prometheus (`cache_gets_total`).

Para ver la caché:

```bash
docker exec redis redis-cli --scan                    # claves
docker exec redis redis-cli TTL "proyectosPorEmpleado::1017000001:0:10"
docker exec redis redis-cli GET "proyectosPorEmpleado::1017000001:0:10"
```

## Observabilidad

| Pilar | Herramienta | Cómo |
|---|---|---|
| Métricas | Prometheus + Micrometer | `/actuator/prometheus` (cada 5 s) y `redis-exporter` |
| Logs | Loki (loki4j) | logs de la app con `traceId`, enviados cada 2 s |
| Trazas | Tempo (OpenTelemetry, OTLP) | una traza por petición, enlazada con sus logs |
| Visualización | Grafana | datasources y dashboard cargados por archivos |

El dashboard **Proyectos GraphQL · Equipo 7** muestra:

- estado del servicio, peticiones y latencia p50/p95/p99 por operación;
- errores por tipo (`graphql_errores_total`, métrica propia);
- aciertos y fallos de caché, y claves y memoria de Redis;
- memoria y CPU de la JVM, y conexiones a la base de datos (Hikari);
- logs (Loki) y trazas recientes (Tempo).

Opcional: [`prometheus.yml`](observabilidad/prometheus/prometheus.yml) incluye, comentado, el *scrape* de
las métricas de Postgres que publica Supabase.

## Arquitectura

Diagrama de contenedores (C4) y de despliegue (UML) en [docs/arquitectura](docs/arquitectura/README.md).

![Contenedores](docs/arquitectura/01-contenedores-c4.png)

## Reglas de validación

| Regla | Tipo de error |
|---|---|
| Todos los textos son obligatorios y tienen longitud máxima | `BAD_REQUEST` |
| La cédula tiene entre 5 y 15 dígitos | `BAD_REQUEST` |
| La fecha final no es anterior a la inicial | `BAD_REQUEST` |
| Hay al menos un empleado y no se repiten cédulas | `BAD_REQUEST` |
| Una cédula existente debe conservar nombre y apellido | `BAD_REQUEST` |
| `pagina` ≥ 0 y `tamano` entre 1 y 50 | `BAD_REQUEST` |
| La cédula consultada debe existir | `NOT_FOUND` |

Los errores llegan en el arreglo `errors` de la respuesta JSON (el tipo en `extensions.classification`).
El registro es transaccional: si algo falla, no se guarda nada.

## Pruebas y evidencias

> ⚠️ Las pruebas **borran las tablas y la caché**. Ejecútelas solo con la base local, nunca contra Supabase.

```bash
docker compose --profile local up -d db redis
./mvnw verify                                  # 11 pruebas de integración (GraphQL, paginación, caché)
npm i --no-save playwright@1.56.1 && npx playwright install chromium
node scripts/evidencias.mjs                    # capturas de GraphiQL (base vacía y app en marcha)
node scripts/evidencias-observabilidad.mjs     # caché, Prometheus, Grafana, frontend (stack completo)
node scripts/diagramas.mjs                     # PNG de los diagramas de arquitectura
```

El flujo de GitHub Actions ([`ci.yml`](.github/workflows/ci.yml)) compila, prueba con PostgreSQL y Redis,
construye la imagen Docker y genera las capturas en [`docs/evidencias`](docs/evidencias).

## Estructura

```
├── src/main/java/com/equipo7/ParcialPractico
│   ├── graphql/      Controlador, manejo de errores (con métrica) y escalar Date
│   ├── servicio/     Reglas de negocio, transacciones, paginación y caché
│   ├── cache/        Configuración de Redis
│   ├── repositorio/  Acceso a datos (JPA)
│   ├── modelo/       Entidades
│   └── dto/          Datos de entrada y salida (incluye ProyectoPagina)
├── src/main/resources
│   ├── graphql/schema.graphqls
│   ├── application.properties
│   └── logback-spring.xml   Envío de logs a Loki
├── supabase/migrations/      Modelo de base de datos (SQL)
├── observabilidad/           Prometheus, Tempo y Grafana (datasources y dashboard)
├── frontend/                 Cliente web (HTML + JS)
├── docs/                     Arquitectura, operaciones y evidencias
├── scripts/                  Generación de evidencias y diagramas
├── Dockerfile
└── docker-compose.yml
```
