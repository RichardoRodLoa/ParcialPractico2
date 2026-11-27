package com.equipo7.ParcialPractico.repositorio;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.equipo7.ParcialPractico.modelo.Proyecto;

public interface ProyectoRepository extends JpaRepository<Proyecto, Long> {

	/**
	 * Proyectos de un empleado con todo su equipo, en una sola consulta.
	 * La subconsulta filtra los proyectos sin recortar la lista de asignaciones.
	 */
	@Query("""
			select distinct p from Proyecto p
			join fetch p.asignaciones a
			join fetch a.empleado
			where p.id in (select x.proyecto.id from Asignacion x where x.empleado.cedula = :cedula)
			order by p.fechaInicio, p.id
			""")
	List<Proyecto> buscarPorCedulaEmpleado(@Param("cedula") String cedula);
}
