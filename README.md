# Gestión de Proyectos y Empleados · API GraphQL

Servicio web para registrar proyectos, asignarles empleados y consultar los proyectos de un empleado.

**Tecnologías:** Java 21, Spring Boot 4, Spring for GraphQL, Spring Data JPA y PostgreSQL (Supabase).

## Ejecución

Requisitos: JDK 21 y Docker.

**1. Base de datos** (elija una opción; ambas usan el puerto 54322 y usuario/clave `postgres`):

```bash
docker compose up -d      # PostgreSQL simple
# o bien, con Supabase CLI:
supabase start && supabase db reset
```

Para un Supabase en la nube, aplique las migraciones (`supabase db push`) y defina
`DB_URL`, `DB_USER` y `DB_PASSWORD`. No guarde la contraseña en el repositorio.

**2. Aplicación**

```bash
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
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

### Query `proyectosPorEmpleado`

```graphql
query {
  proyectosPorEmpleado(cedula: "1017000001") {
    nombre
    descripcion
    fechaInicio
    fechaFin
    estado
    asignaciones { rol empleado { cedula nombre apellido } }
  }
}
```

`asignaciones` incluye todo el equipo de cada proyecto, no solo el empleado consultado.

### Desde la terminal

```bash
curl -s http://localhost:8080/graphql -H 'Content-Type: application/json' \
  -d '{"query":"{ proyectosPorEmpleado(cedula: \"1017000001\") { nombre estado } }"}'
```

## Reglas de validación

| Regla | Tipo de error |
|---|---|
| Todos los textos son obligatorios y tienen longitud máxima | `BAD_REQUEST` |
| La cédula tiene entre 5 y 15 dígitos | `BAD_REQUEST` |
| La fecha final no es anterior a la inicial | `BAD_REQUEST` |
| Hay al menos un empleado y no se repiten cédulas | `BAD_REQUEST` |
| Una cédula existente debe conservar nombre y apellido | `BAD_REQUEST` |
| La cédula consultada debe existir | `NOT_FOUND` |

Los errores llegan en el arreglo `errors` de la respuesta JSON (el tipo en `extensions.classification`).
El registro es transaccional: si algo falla, no se guarda nada.

## Pruebas y evidencias

> ⚠️ Las pruebas **borran el contenido de las tablas**. Ejecútelas solo contra una base local o de pruebas.

```bash
./mvnw verify                  # pruebas de integración (requiere la base de datos)
node scripts/evidencias.mjs    # capturas y respuestas (requiere la app en marcha y la base vacía)
```

El flujo de GitHub Actions ([`ci.yml`](.github/workflows/ci.yml)) compila, prueba y genera las
capturas en [`docs/evidencias`](docs/evidencias).

## Estructura

```
src/main/java/com/equipo7/ParcialPractico
├── graphql/      Controlador, manejo de errores y escalar Date
├── servicio/     Reglas de negocio y transacciones
├── repositorio/  Acceso a datos (JPA)
├── modelo/       Entidades
└── dto/          Datos de entrada y salida
```
