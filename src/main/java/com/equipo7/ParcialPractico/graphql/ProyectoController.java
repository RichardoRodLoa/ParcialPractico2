package com.equipo7.ParcialPractico.graphql;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import com.equipo7.ParcialPractico.dto.ProyectoDto;
import com.equipo7.ParcialPractico.dto.ProyectoInput;
import com.equipo7.ParcialPractico.dto.ProyectoPagina;
import com.equipo7.ParcialPractico.servicio.ProyectoService;

@Controller
public class ProyectoController {

	private final ProyectoService servicio;

	public ProyectoController(ProyectoService servicio) {
		this.servicio = servicio;
	}

	@QueryMapping
	public ProyectoPagina proyectosPorEmpleado(@Argument String cedula, @Argument int pagina, @Argument int tamano) {
		return servicio.proyectosPorEmpleado(cedula, pagina, tamano);
	}

	@QueryMapping
	public ProyectoPagina proyectos(@Argument int pagina, @Argument int tamano) {
		return servicio.proyectos(pagina, tamano);
	}

	@MutationMapping
	public ProyectoDto registrarProyecto(@Argument ProyectoInput input) {
		return servicio.registrar(input);
	}
}
