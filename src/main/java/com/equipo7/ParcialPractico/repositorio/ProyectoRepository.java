package com.equipo7.ParcialPractico.repositorio;

import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.equipo7.ParcialPractico.modelo.Proyecto;

/**
 * La paginación se hace en dos pasos: primero una página de IDs (LIMIT/OFFSET en la base de datos) y luego
 * los proyectos de esa página con todo su equipo. Paginar directamente con "join fetch" obligaría a
 * Hibernate a traer todas las filas y paginar en memoria.
 */
public interface ProyectoRepository extends JpaRepository<Proyecto, Long> {

	@Query(value = """
			select p.id from Proyecto p
			where exists (select 1 from Asignacion a where a.proyecto = p and a.empleado.cedula = :cedula)
			order by p.fechaInicio, p.id
			""", countQuery = """
			select count(p) from Proyecto p
			where exists (select 1 from Asignacion a where a.proyecto = p and a.empleado.cedula = :cedula)
			""")
	Page<Long> idsPorCedulaEmpleado(@Param("cedula") String cedula, Pageable pageable);

	@Query(value = "select p.id from Proyecto p order by p.fechaInicio, p.id",
			countQuery = "select count(p) from Proyecto p")
	Page<Long> idsPaginados(Pageable pageable);

	/** Proyectos con sus asignaciones y empleados, en una sola consulta. */
	@Query("""
			select distinct p from Proyecto p
			join fetch p.asignaciones a
			join fetch a.empleado
			where p.id in :ids
			order by p.fechaInicio, p.id
			""")
	List<Proyecto> buscarConEquipo(@Param("ids") Collection<Long> ids);
}
