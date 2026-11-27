# Arquitectura de la solución

## Diagrama de contenedores (C4 · nivel 2)

```mermaid
flowchart LR
    usuario(["👤 Usuario<br/>(navegador)"])

    subgraph docker["Docker Compose"]
        direction LR
        front["<b>Frontend</b><br/>HTML + JS · nginx<br/>:5173"]
        subgraph api["API GraphQL · Spring Boot 4 · :8080"]
            direction TB
            ctrl["graphql/<br/>ProyectoController<br/>ManejadorErrores"]
            svc["servicio/<br/>ProyectoService<br/>@Cacheable · @CacheEvict<br/>paginación"]
            repo["repositorio/<br/>Spring Data JPA"]
            act["Actuator<br/>/actuator/prometheus<br/>/actuator/health"]
            ctrl --> svc --> repo
        end
        redis[("<b>Redis 7.4</b><br/>caché de consultas<br/>TTL 10 min · :6379")]
        rexp["redis-exporter<br/>:9121"]
        prom["<b>Prometheus</b><br/>métricas · :9090"]
        loki["<b>Loki</b><br/>logs · :3100"]
        tempo["<b>Tempo</b><br/>trazas OTLP · :4318"]
        graf["<b>Grafana</b><br/>dashboards · :3000"]
        db[("PostgreSQL 17<br/>(perfil local) · :54322")]
    end

    supa[("<b>Supabase</b><br/>PostgreSQL gestionado<br/>empleado · proyecto · asignacion")]

    usuario -->|"HTTP"| front
    usuario -->|"GraphiQL<br/>/graphiql"| ctrl
    front -->|"POST /graphql (JSON)"| ctrl
    svc -->|"get / put / evict"| redis
    repo -->|"JDBC · Session pooler · SSL"| supa
    repo -.->|"JDBC (alternativa local)"| db
    rexp --> redis
    prom -->|"scrape 5 s"| act
    prom -->|"scrape"| rexp
    api -->|"logs (loki4j)"| loki
    api -->|"trazas (OpenTelemetry)"| tempo
    graf --> prom
    graf --> loki
    graf --> tempo
    usuario -->|"dashboards"| graf
```

## Diagrama de despliegue (UML)

```mermaid
flowchart TB
    subgraph pc["Nodo: Docker Engine"]
        direction LR
        subgraph net["Red Docker interna"]
            c1["«contenedor»<br/>frontend<br/>nginx:1.27-alpine"]
            c2["«contenedor»<br/>app<br/>equipo7/proyectos-graphql:1.0<br/>eclipse-temurin:21-jre"]
            c3["«contenedor»<br/>redis<br/>redis:7.4-alpine"]
            c4["«contenedor»<br/>redis-exporter"]
            c5["«contenedor»<br/>prometheus<br/>prom/prometheus:v3.5.0"]
            c6["«contenedor»<br/>grafana<br/>grafana/grafana:12.1.0"]
            c7["«contenedor»<br/>loki<br/>grafana/loki:3.5.3"]
            c8["«contenedor»<br/>tempo<br/>grafana/tempo:2.8.1"]
            c9["«contenedor»<br/>db (perfil local)<br/>postgres:17"]
        end
    end
    subgraph nube["Nodo: Supabase Cloud"]
        pool["Supavisor<br/>Session pooler :5432"]
        pg[("PostgreSQL")]
        pool --> pg
    end
    c2 -->|"TCP 5432 · TLS"| pool
    c2 --> c3
    c2 --> c7
    c2 --> c8
    c2 -.-> c9
    c4 --> c3
    c5 --> c2
    c5 --> c4
    c6 --> c5
    c6 --> c7
    c6 --> c8
    c1 -->|"navegador → :8080"| c2
```

## Flujo de una consulta

1. El cliente (frontend o GraphiQL) envía `proyectosPorEmpleado(cedula, pagina, tamano)` a `POST /graphql`.
2. `ProyectoService` busca la clave `proyectosPorEmpleado::<cedula>:<pagina>:<tamano>` en Redis.
   - **Acierto:** devuelve el JSON guardado sin tocar la base de datos.
   - **Fallo:** consulta una página de IDs (`LIMIT/OFFSET`) y luego los proyectos con su equipo
     (`join fetch`), guarda el resultado en Redis y lo devuelve.
3. `registrarProyecto` guarda en una transacción y, al confirmarse, invalida las cachés.
4. Cada petición genera métricas (Prometheus), una traza (Tempo) y logs con el `traceId` (Loki),
   visibles en Grafana.
