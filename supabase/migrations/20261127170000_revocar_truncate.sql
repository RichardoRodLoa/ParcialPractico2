-- La migración remote_schema concede TRUNCATE (y MAINTAIN, REFERENCES, TRIGGER) a los roles de la
-- API pública de Supabase. RLS no protege contra TRUNCATE, así que se revocan: solo el backend
-- (rol postgres, dueño de las tablas) accede a los datos.
REVOKE ALL ON TABLE public.empleado, public.proyecto, public.asignacion FROM anon, authenticated;

ALTER DEFAULT PRIVILEGES FOR ROLE postgres IN SCHEMA public
    REVOKE MAINTAIN, REFERENCES, TRIGGER, TRUNCATE ON TABLES FROM anon, authenticated;
