-- Gestión de proyectos y empleados.
-- Relación N:M entre empleado y proyecto, resuelta con la tabla asignacion,
-- que guarda el rol del empleado en cada proyecto.

CREATE TABLE public.empleado (
    id       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cedula   VARCHAR(15)  NOT NULL UNIQUE,
    nombre   VARCHAR(100) NOT NULL,
    apellido VARCHAR(100) NOT NULL
);

CREATE TABLE public.proyecto (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre       VARCHAR(150)  NOT NULL,
    descripcion  VARCHAR(2000) NOT NULL,
    fecha_inicio DATE          NOT NULL,
    fecha_fin    DATE          NOT NULL,
    estado       VARCHAR(10)   NOT NULL,
    CONSTRAINT proyecto_estado_valido CHECK (estado IN ('ACTIVO', 'INACTIVO')),
    CONSTRAINT proyecto_fechas_validas CHECK (fecha_fin >= fecha_inicio)
);

CREATE TABLE public.asignacion (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    proyecto_id BIGINT       NOT NULL REFERENCES public.proyecto (id) ON DELETE CASCADE,
    empleado_id BIGINT       NOT NULL REFERENCES public.empleado (id) ON DELETE RESTRICT,
    rol         VARCHAR(100) NOT NULL,
    CONSTRAINT asignacion_unica UNIQUE (proyecto_id, empleado_id)
);

CREATE INDEX asignacion_empleado_idx ON public.asignacion (empleado_id);

-- En Supabase el esquema public se expone por su API REST: se activa RLS sin
-- políticas para que solo el backend (dueño de las tablas) acceda a los datos.
ALTER TABLE public.empleado   ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.proyecto   ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.asignacion ENABLE ROW LEVEL SECURITY;
