package com.equipo7.ParcialPractico.dto;

import java.time.LocalDate;
import java.util.List;

import com.equipo7.ParcialPractico.modelo.EstadoProyecto;

public record ProyectoInput(
		String nombre,
		String descripcion,
		LocalDate fechaInicio,
		LocalDate fechaFin,
		EstadoProyecto estado,
		List<EmpleadoAsignadoInput> empleados) {
}
