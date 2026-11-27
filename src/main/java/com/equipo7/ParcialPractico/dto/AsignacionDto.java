package com.equipo7.ParcialPractico.dto;

import com.equipo7.ParcialPractico.modelo.Asignacion;

public record AsignacionDto(String rol, EmpleadoDto empleado) {

	static AsignacionDto desde(Asignacion a) {
		return new AsignacionDto(a.getRol(), EmpleadoDto.desde(a.getEmpleado()));
	}
}
