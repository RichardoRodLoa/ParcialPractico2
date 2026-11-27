# Evidencias de caché, paginación y observabilidad

Generadas con `scripts/evidencias-observabilidad.mjs` el 2026-11-27T16:34:41.498Z.

## Caché en Redis

| Llamada | Resultado esperado | Tiempo |
|---|---|---|
| 1 | Cache miss (consulta la base) | 642.8 ms |
| 2 | Cache hit (Redis) | 74.9 ms |
| 3 | Cache hit (Redis) | 24.3 ms |

Claves en Redis (`redis-cli --scan`):

```
proyectosPorEmpleado::1017000001:0:10
```

TTL de `proyectosPorEmpleado::1017000001:0:10`: 599 s

Valor guardado (JSON):

```json
{"contenido":[{"id":1,"nombre":"Portal de clientes","descripcion":"Portal web de autoservicio","fechaInicio":"2026-02-02","fechaFin":"2026-08-31","estado":"ACTIVO","asignaciones":[{"rol":"Líder técnica","empleado":{"id":1,"cedula":"1017000001","nombre":"Ana","apellido":"Gómez"}},{"rol":"Desarrollador backend","empleado":{"id":2,"cedula":"1017000002","nombre":"Carlos","apellido":"Ruiz"}}]},{"id":2,"nombre":"App móvil de inventario","descripcion":"Control de inventario desde el celular","fechaInicio":"2026-09-01","fechaFin":"2027-03-31","estado":"INACTIVO","asignaciones":[{"rol":"Arquitecta","empleado":{"id":1,"cedula":"1017000001","nombre":"Ana","apellido":"Gómez"}},{"rol":"Analista QA","empleado":{"id":3,"cedula":"1017000003","nombre":"Marta","apellido":"López"}}]}],"pagina":0,"tamano":10,"totalElementos":2,"totalPaginas":1,"tieneSiguiente":false,"tieneAnterior":false}
```

Después de `registrarProyecto`, claves en Redis:

```
(vacío: caché invalidada)
```

## Tráfico generado

259 rondas de consultas (con aciertos, fallos de caché y errores).

## Prometheus: objetivos de scraping

URL: http://localhost:9090/targets

![Prometheus: objetivos de scraping](01-prometheus-targets.png)

## Prometheus: peticiones GraphQL por segundo

URL: http://localhost:9090/query?g0.expr=sum%20by%20(graphql_operation_type)%20(rate(graphql_request_seconds_count%5B1m%5D))&g0.tab=graph&g0.range_input=15m

![Prometheus: peticiones GraphQL por segundo](02-prometheus-consulta.png)

## Prometheus: aciertos y fallos de caché

URL: http://localhost:9090/query?g0.expr=sum%20by%20(cache%2C%20result)%20(cache_gets_total%7Bresult%3D~%22hit%7Cmiss%22%7D)&g0.tab=table

![Prometheus: aciertos y fallos de caché](03-prometheus-cache.png)

## Grafana: dashboard del servicio

URL: http://localhost:3000/d/proyectos-graphql?orgId=1&from=now-5m&to=now

![Grafana: dashboard del servicio](04-grafana-dashboard.png)

## Actuator: estado del servicio (BD y Redis)

URL: http://localhost:8080/actuator/health

![Actuator: estado del servicio (BD y Redis)](05-actuator-health.png)

## Frontend: consulta paginada

URL: http://localhost:5173

![Frontend: consulta paginada](06-frontend.png)
