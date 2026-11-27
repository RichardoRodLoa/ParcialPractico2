# Evidencias de funcionamiento

Generadas con `scripts/evidencias.mjs` el 2026-11-27T15:51:54.243Z.

## Registrar un proyecto con dos empleados nuevos

![Registrar un proyecto con dos empleados nuevos](01-registrar-portal.png)

Operación:

```graphql
mutation RegistrarProyecto($input: ProyectoInput!) {
  registrarProyecto(input: $input) {
    id
    nombre
    descripcion
    fechaInicio
    fechaFin
    estado
    asignaciones {
      rol
      empleado {
        cedula
        nombre
        apellido
      }
    }
  }
}
```

Variables:

```json
{
  "input": {
    "nombre": "Portal de clientes",
    "descripcion": "Portal web de autoservicio",
    "fechaInicio": "2026-02-02",
    "fechaFin": "2026-08-31",
    "estado": "ACTIVO",
    "empleados": [
      {
        "nombre": "Ana",
        "apellido": "Gómez",
        "cedula": "1017000001",
        "rol": "Líder técnica"
      },
      {
        "nombre": "Carlos",
        "apellido": "Ruiz",
        "cedula": "1017000002",
        "rol": "Desarrollador backend"
      }
    ]
  }
}
```

Respuesta:

```json
{
  "data": {
    "registrarProyecto": {
      "id": "1",
      "nombre": "Portal de clientes",
      "descripcion": "Portal web de autoservicio",
      "fechaInicio": "2026-02-02",
      "fechaFin": "2026-08-31",
      "estado": "ACTIVO",
      "asignaciones": [
        {
          "rol": "Líder técnica",
          "empleado": {
            "cedula": "1017000001",
            "nombre": "Ana",
            "apellido": "Gómez"
          }
        },
        {
          "rol": "Desarrollador backend",
          "empleado": {
            "cedula": "1017000002",
            "nombre": "Carlos",
            "apellido": "Ruiz"
          }
        }
      ]
    }
  }
}
```

## Registrar otro proyecto reutilizando un empleado

![Registrar otro proyecto reutilizando un empleado](02-registrar-app.png)

Operación:

```graphql
mutation RegistrarProyecto($input: ProyectoInput!) {
  registrarProyecto(input: $input) {
    id
    nombre
    descripcion
    fechaInicio
    fechaFin
    estado
    asignaciones {
      rol
      empleado {
        cedula
        nombre
        apellido
      }
    }
  }
}
```

Variables:

```json
{
  "input": {
    "nombre": "App móvil de inventario",
    "descripcion": "Control de inventario desde el celular",
    "fechaInicio": "2026-09-01",
    "fechaFin": "2027-03-31",
    "estado": "INACTIVO",
    "empleados": [
      {
        "nombre": "Ana",
        "apellido": "Gómez",
        "cedula": "1017000001",
        "rol": "Arquitecta"
      },
      {
        "nombre": "Marta",
        "apellido": "López",
        "cedula": "1017000003",
        "rol": "Analista QA"
      }
    ]
  }
}
```

Respuesta:

```json
{
  "data": {
    "registrarProyecto": {
      "id": "2",
      "nombre": "App móvil de inventario",
      "descripcion": "Control de inventario desde el celular",
      "fechaInicio": "2026-09-01",
      "fechaFin": "2027-03-31",
      "estado": "INACTIVO",
      "asignaciones": [
        {
          "rol": "Arquitecta",
          "empleado": {
            "cedula": "1017000001",
            "nombre": "Ana",
            "apellido": "Gómez"
          }
        },
        {
          "rol": "Analista QA",
          "empleado": {
            "cedula": "1017000003",
            "nombre": "Marta",
            "apellido": "López"
          }
        }
      ]
    }
  }
}
```

## Consultar los proyectos de un empleado (página 0)

![Consultar los proyectos de un empleado (página 0)](03-consultar-proyectos.png)

Operación:

```graphql
query ProyectosPorEmpleado($cedula: String!, $pagina: Int!, $tamano: Int!) {
  proyectosPorEmpleado(cedula: $cedula, pagina: $pagina, tamano: $tamano) {
    contenido {
      id
      nombre
      descripcion
      fechaInicio
      fechaFin
      estado
      asignaciones {
        rol
        empleado {
          cedula
          nombre
          apellido
        }
      }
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

Variables:

```json
{
  "cedula": "1017000001",
  "pagina": 0,
  "tamano": 10
}
```

Respuesta:

```json
{
  "data": {
    "proyectosPorEmpleado": {
      "contenido": [
        {
          "id": "1",
          "nombre": "Portal de clientes",
          "descripcion": "Portal web de autoservicio",
          "fechaInicio": "2026-02-02",
          "fechaFin": "2026-08-31",
          "estado": "ACTIVO",
          "asignaciones": [
            {
              "rol": "Líder técnica",
              "empleado": {
                "cedula": "1017000001",
                "nombre": "Ana",
                "apellido": "Gómez"
              }
            },
            {
              "rol": "Desarrollador backend",
              "empleado": {
                "cedula": "1017000002",
                "nombre": "Carlos",
                "apellido": "Ruiz"
              }
            }
          ]
        },
        {
          "id": "2",
          "nombre": "App móvil de inventario",
          "descripcion": "Control de inventario desde el celular",
          "fechaInicio": "2026-09-01",
          "fechaFin": "2027-03-31",
          "estado": "INACTIVO",
          "asignaciones": [
            {
              "rol": "Arquitecta",
              "empleado": {
                "cedula": "1017000001",
                "nombre": "Ana",
                "apellido": "Gómez"
              }
            },
            {
              "rol": "Analista QA",
              "empleado": {
                "cedula": "1017000003",
                "nombre": "Marta",
                "apellido": "López"
              }
            }
          ]
        }
      ],
      "pagina": 0,
      "tamano": 10,
      "totalElementos": 2,
      "totalPaginas": 1,
      "tieneSiguiente": false,
      "tieneAnterior": false
    }
  }
}
```

## Error: la cédula no existe

![Error: la cédula no existe](04-error-no-existe.png)

Operación:

```graphql
query ProyectosPorEmpleado($cedula: String!) {
  proyectosPorEmpleado(cedula: $cedula) {
    id
    nombre
    descripcion
    fechaInicio
    fechaFin
    estado
    asignaciones {
      rol
      empleado {
        cedula
        nombre
        apellido
      }
    }
  }
}
```

Variables:

```json
{
  "cedula": "9999999999"
}
```

Respuesta:

```json
{
  "errors": [
    {
      "message": "Validation error (FieldUndefined@[proyectosPorEmpleado/id]) : Field 'id' in type 'ProyectoPagina' is undefined",
      "locations": [
        {
          "line": 3,
          "column": 5
        }
      ],
      "extensions": {
        "classification": "ValidationError"
      }
    },
    {
      "message": "Validation error (FieldUndefined@[proyectosPorEmpleado/nombre]) : Field 'nombre' in type 'ProyectoPagina' is undefined",
      "locations": [
        {
          "line": 4,
          "column": 5
        }
      ],
      "extensions": {
        "classification": "ValidationError"
      }
    },
    {
      "message": "Validation error (FieldUndefined@[proyectosPorEmpleado/descripcion]) : Field 'descripcion' in type 'ProyectoPagina' is undefined",
      "locations": [
        {
          "line": 5,
          "column": 5
        }
      ],
      "extensions": {
        "classification": "ValidationError"
      }
    },
    {
      "message": "Validation error (FieldUndefined@[proyectosPorEmpleado/fechaInicio]) : Field 'fechaInicio' in type 'ProyectoPagina' is undefined",
      "locations": [
        {
          "line": 6,
          "column": 5
        }
      ],
      "extensions": {
        "classification": "ValidationError"
      }
    },
    {
      "message": "Validation error (FieldUndefined@[proyectosPorEmpleado/fechaFin]) : Field 'fechaFin' in type 'ProyectoPagina' is undefined",
      "locations": [
        {
          "line": 7,
          "column": 5
        }
      ],
      "extensions": {
        "classification": "ValidationError"
      }
    },
    {
      "message": "Validation error (FieldUndefined@[proyectosPorEmpleado/estado]) : Field 'estado' in type 'ProyectoPagina' is undefined",
      "locations": [
        {
          "line": 8,
          "column": 5
        }
      ],
      "extensions": {
        "classification": "ValidationError"
      }
    },
    {
      "message": "Validation error (FieldUndefined@[proyectosPorEmpleado/asignaciones]) : Field 'asignaciones' in type 'ProyectoPagina' is undefined",
      "locations": [
        {
          "line": 9,
          "column": 5
        }
      ],
      "extensions": {
        "classification": "ValidationError"
      }
    }
  ]
}
```

## Error: fecha final anterior a la inicial

![Error: fecha final anterior a la inicial](05-error-fechas.png)

Operación:

```graphql
mutation RegistrarProyecto($input: ProyectoInput!) {
  registrarProyecto(input: $input) {
    id
    nombre
    descripcion
    fechaInicio
    fechaFin
    estado
    asignaciones {
      rol
      empleado {
        cedula
        nombre
        apellido
      }
    }
  }
}
```

Variables:

```json
{
  "input": {
    "nombre": "Proyecto inválido",
    "descripcion": "Fechas incoherentes",
    "fechaInicio": "2026-12-01",
    "fechaFin": "2026-01-01",
    "estado": "ACTIVO",
    "empleados": [
      {
        "nombre": "Carlos",
        "apellido": "Ruiz",
        "cedula": "1017000002",
        "rol": "Desarrollador"
      }
    ]
  }
}
```

Respuesta:

```json
{
  "errors": [
    {
      "message": "La fecha de finalización no puede ser anterior a la fecha de inicio",
      "locations": [
        {
          "line": 2,
          "column": 3
        }
      ],
      "path": [
        "registrarProyecto"
      ],
      "extensions": {
        "classification": "BAD_REQUEST"
      }
    }
  ],
  "data": null
}
```

## Paginación: página 0 con tamaño 1

![Paginación: página 0 con tamaño 1](06-paginacion-pagina-0.png)

Operación:

```graphql
query ProyectosPorEmpleado($cedula: String!, $pagina: Int!, $tamano: Int!) {
  proyectosPorEmpleado(cedula: $cedula, pagina: $pagina, tamano: $tamano) {
    contenido {
      id
      nombre
      descripcion
      fechaInicio
      fechaFin
      estado
      asignaciones {
        rol
        empleado {
          cedula
          nombre
          apellido
        }
      }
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

Variables:

```json
{
  "cedula": "1017000001",
  "pagina": 0,
  "tamano": 1
}
```

Respuesta:

```json
{
  "data": {
    "proyectosPorEmpleado": {
      "contenido": [
        {
          "id": "1",
          "nombre": "Portal de clientes",
          "descripcion": "Portal web de autoservicio",
          "fechaInicio": "2026-02-02",
          "fechaFin": "2026-08-31",
          "estado": "ACTIVO",
          "asignaciones": [
            {
              "rol": "Líder técnica",
              "empleado": {
                "cedula": "1017000001",
                "nombre": "Ana",
                "apellido": "Gómez"
              }
            },
            {
              "rol": "Desarrollador backend",
              "empleado": {
                "cedula": "1017000002",
                "nombre": "Carlos",
                "apellido": "Ruiz"
              }
            }
          ]
        }
      ],
      "pagina": 0,
      "tamano": 1,
      "totalElementos": 2,
      "totalPaginas": 2,
      "tieneSiguiente": true,
      "tieneAnterior": false
    }
  }
}
```

## Paginación: página 1 con tamaño 1

![Paginación: página 1 con tamaño 1](07-paginacion-pagina-1.png)

Operación:

```graphql
query ProyectosPorEmpleado($cedula: String!, $pagina: Int!, $tamano: Int!) {
  proyectosPorEmpleado(cedula: $cedula, pagina: $pagina, tamano: $tamano) {
    contenido {
      id
      nombre
      descripcion
      fechaInicio
      fechaFin
      estado
      asignaciones {
        rol
        empleado {
          cedula
          nombre
          apellido
        }
      }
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

Variables:

```json
{
  "cedula": "1017000001",
  "pagina": 1,
  "tamano": 1
}
```

Respuesta:

```json
{
  "data": {
    "proyectosPorEmpleado": {
      "contenido": [
        {
          "id": "2",
          "nombre": "App móvil de inventario",
          "descripcion": "Control de inventario desde el celular",
          "fechaInicio": "2026-09-01",
          "fechaFin": "2027-03-31",
          "estado": "INACTIVO",
          "asignaciones": [
            {
              "rol": "Arquitecta",
              "empleado": {
                "cedula": "1017000001",
                "nombre": "Ana",
                "apellido": "Gómez"
              }
            },
            {
              "rol": "Analista QA",
              "empleado": {
                "cedula": "1017000003",
                "nombre": "Marta",
                "apellido": "López"
              }
            }
          ]
        }
      ],
      "pagina": 1,
      "tamano": 1,
      "totalElementos": 2,
      "totalPaginas": 2,
      "tieneSiguiente": false,
      "tieneAnterior": true
    }
  }
}
```

## Listar todos los proyectos (paginado)

![Listar todos los proyectos (paginado)](08-listar-proyectos.png)

Operación:

```graphql
query Proyectos($pagina: Int!, $tamano: Int!) {
  proyectos(pagina: $pagina, tamano: $tamano) {
    contenido {
      id
      nombre
      estado
      fechaInicio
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

Variables:

```json
{
  "pagina": 0,
  "tamano": 5
}
```

Respuesta:

```json
{
  "data": {
    "proyectos": {
      "contenido": [
        {
          "id": "1",
          "nombre": "Portal de clientes",
          "estado": "ACTIVO",
          "fechaInicio": "2026-02-02"
        },
        {
          "id": "2",
          "nombre": "App móvil de inventario",
          "estado": "INACTIVO",
          "fechaInicio": "2026-09-01"
        }
      ],
      "pagina": 0,
      "tamano": 5,
      "totalElementos": 2,
      "totalPaginas": 1,
      "tieneSiguiente": false,
      "tieneAnterior": false
    }
  }
}
```

## Error: tamaño de página fuera de rango

![Error: tamaño de página fuera de rango](09-error-tamano-pagina.png)

Operación:

```graphql
query Proyectos($pagina: Int!, $tamano: Int!) {
  proyectos(pagina: $pagina, tamano: $tamano) {
    contenido {
      id
      nombre
      estado
      fechaInicio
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

Variables:

```json
{
  "pagina": 0,
  "tamano": 500
}
```

Respuesta:

```json
{
  "errors": [
    {
      "message": "El tamaño de página debe estar entre 1 y 50",
      "locations": [
        {
          "line": 2,
          "column": 3
        }
      ],
      "path": [
        "proyectos"
      ],
      "extensions": {
        "classification": "BAD_REQUEST"
      }
    }
  ],
  "data": null
}
```

## Documentación: Query

![Documentación de Query](00-documentacion-query.png)

## Documentación: Mutation

![Documentación de Mutation](00-documentacion-mutation.png)
