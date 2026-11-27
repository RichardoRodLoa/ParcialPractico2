package com.equipo7.ParcialPractico.dto;

import com.equipo7.ParcialPractico.modelo.Empleado;

public record EmpleadoDto(Long id, String cedula, String nombre, String apellido) {

	static EmpleadoDto desde(Empleado e) {
		return new EmpleadoDto(e.getId(), e.getCedula(), e.getNombre(), e.getApellido());
	}
}
