# Evidencias de funcionamiento

Generadas con `scripts/evidencias.mjs` el 2026-11-27T14:36:56.534Z.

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

## Consultar los proyectos de un empleado

![Consultar los proyectos de un empleado](03-consultar-proyectos.png)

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
  "cedula": "1017000001"
}
```

Respuesta:

```json
{
  "data": {
    "proyectosPorEmpleado": [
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
    ]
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
      "message": "No existe un empleado con la cédula 9999999999",
      "locations": [
        {
          "line": 2,
          "column": 3
        }
      ],
      "path": [
        "proyectosPorEmpleado"
      ],
      "extensions": {
        "classification": "NOT_FOUND"
      }
    }
  ],
  "data": null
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

## Documentación: Query

![Documentación de Query](00-documentacion-query.png)

## Documentación: Mutation

![Documentación de Mutation](00-documentacion-mutation.png)
