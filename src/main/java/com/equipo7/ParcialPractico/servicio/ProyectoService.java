package com.equipo7.ParcialPractico.servicio;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.equipo7.ParcialPractico.dto.EmpleadoAsignadoInput;
import com.equipo7.ParcialPractico.dto.ProyectoDto;
import com.equipo7.ParcialPractico.dto.ProyectoInput;
import com.equipo7.ParcialPractico.modelo.Empleado;
import com.equipo7.ParcialPractico.modelo.Proyecto;
import com.equipo7.ParcialPractico.repositorio.EmpleadoRepository;
import com.equipo7.ParcialPractico.repositorio.ProyectoRepository;

@Service
public class ProyectoService {

	private static final Pattern CEDULA = Pattern.compile("[0-9]{5,15}");

	private final ProyectoRepository proyectos;
	private final EmpleadoRepository empleados;

	public ProyectoService(ProyectoRepository proyectos, EmpleadoRepository empleados) {
		this.proyectos = proyectos;
		this.empleados = empleados;
	}

	@Transactional(readOnly = true)
	public List<ProyectoDto> proyectosPorEmpleado(String cedula) {
		String limpia = validarCedula(cedula);
		if (!empleados.existsByCedula(limpia)) {
			throw new RecursoNoEncontradoException("No existe un empleado con la cédula " + limpia);
		}
		return proyectos.buscarPorCedulaEmpleado(limpia).stream().map(ProyectoDto::desde).toList();
	}

	/** Registra el proyecto y sus asignaciones. Cualquier error revierte todo. */
	@Transactional
	public ProyectoDto registrar(ProyectoInput input) {
		String nombre = texto(input.nombre(), "nombre del proyecto", 150);
		String descripcion = texto(input.descripcion(), "descripción", 2000);
		if (input.fechaFin().isBefore(input.fechaInicio())) {
			throw new DatosInvalidosException("La fecha de finalización no puede ser anterior a la fecha de inicio");
		}
		if (input.empleados().isEmpty()) {
			throw new DatosInvalidosException("El proyecto debe tener al menos un empleado asignado");
		}

		Proyecto proyecto = new Proyecto(nombre, descripcion, input.fechaInicio(), input.fechaFin(), input.estado());
		Set<String> cedulas = new HashSet<>();
		for (EmpleadoAsignadoInput datos : input.empleados()) {
			String cedula = validarCedula(datos.cedula());
			if (!cedulas.add(cedula)) {
				throw new DatosInvalidosException("La cédula " + cedula + " está repetida en la lista de empleados");
			}
			String rol = texto(datos.rol(), "rol", 100);
			proyecto.asignar(obtenerORegistrar(cedula, datos), rol);
		}
		return ProyectoDto.desde(proyectos.saveAndFlush(proyecto));
	}

	private Empleado obtenerORegistrar(String cedula, EmpleadoAsignadoInput datos) {
		String nombre = texto(datos.nombre(), "nombre del empleado", 100);
		String apellido = texto(datos.apellido(), "apellido del empleado", 100);
		return empleados.findByCedula(cedula)
				.map(existente -> {
					if (!existente.getNombre().equalsIgnoreCase(nombre)
							|| !existente.getApellido().equalsIgnoreCase(apellido)) {
						throw new DatosInvalidosException("La cédula " + cedula
								+ " ya está registrada con otro nombre o apellido");
					}
					return existente;
				})
				.orElseGet(() -> empleados.save(new Empleado(cedula, nombre, apellido)));
	}

	private static String validarCedula(String cedula) {
		String limpia = cedula == null ? "" : cedula.strip();
		if (!CEDULA.matcher(limpia).matches()) {
			throw new DatosInvalidosException("La cédula debe contener solo dígitos (entre 5 y 15)");
		}
		return limpia;
	}

	private static String texto(String valor, String campo, int maximo) {
		String limpio = valor == null ? "" : valor.strip();
		if (limpio.isEmpty()) {
			throw new DatosInvalidosException("El campo " + campo + " es obligatorio");
		}
		if (limpio.length() > maximo) {
			throw new DatosInvalidosException("El campo " + campo + " admite máximo " + maximo + " caracteres");
		}
		return limpio;
	}
}
