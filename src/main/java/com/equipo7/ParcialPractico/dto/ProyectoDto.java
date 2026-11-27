package com.equipo7.ParcialPractico.dto;

import java.time.LocalDate;
import java.util.List;

import com.equipo7.ParcialPractico.modelo.EstadoProyecto;
import com.equipo7.ParcialPractico.modelo.Proyecto;

/** Vista de un proyecto, completamente cargada dentro de la transacción. */
public record ProyectoDto(
		Long id,
		String nombre,
		String descripcion,
		LocalDate fechaInicio,
		LocalDate fechaFin,
		EstadoProyecto estado,
		List<AsignacionDto> asignaciones) {

	public static ProyectoDto desde(Proyecto p) {
		return new ProyectoDto(p.getId(), p.getNombre(), p.getDescripcion(), p.getFechaInicio(), p.getFechaFin(),
				p.getEstado(), p.getAsignaciones().stream().map(AsignacionDto::desde).toList());
	}
}
