package com.equipo7.ParcialPractico.servicio;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.equipo7.ParcialPractico.cache.CacheConfig;
import com.equipo7.ParcialPractico.dto.EmpleadoAsignadoInput;
import com.equipo7.ParcialPractico.dto.ProyectoDto;
import com.equipo7.ParcialPractico.dto.ProyectoInput;
import com.equipo7.ParcialPractico.dto.ProyectoPagina;
import com.equipo7.ParcialPractico.modelo.Empleado;
import com.equipo7.ParcialPractico.modelo.Proyecto;
import com.equipo7.ParcialPractico.repositorio.EmpleadoRepository;
import com.equipo7.ParcialPractico.repositorio.ProyectoRepository;

@Service
public class ProyectoService {

	private static final Logger log = LoggerFactory.getLogger(ProyectoService.class);
	private static final Pattern CEDULA = Pattern.compile("[0-9]{5,15}");
	public static final int TAMANO_MAXIMO = 50;

	private final ProyectoRepository proyectos;
	private final EmpleadoRepository empleados;

	public ProyectoService(ProyectoRepository proyectos, EmpleadoRepository empleados) {
		this.proyectos = proyectos;
		this.empleados = empleados;
	}

	/** Proyectos del empleado, ordenados por fecha de inicio. El resultado se guarda en Redis. */
	@Cacheable(cacheNames = CacheConfig.PROYECTOS_POR_EMPLEADO, key = "#cedula.strip() + ':' + #pagina + ':' + #tamano")
	@Transactional(readOnly = true)
	public ProyectoPagina proyectosPorEmpleado(String cedula, int pagina, int tamano) {
		String limpia = validarCedula(cedula);
		PageRequest solicitud = paginacion(pagina, tamano);
		log.info("Cache miss: consultando la base de datos (cedula={}, pagina={}, tamano={})", limpia, pagina, tamano);
		if (!empleados.existsByCedula(limpia)) {
			throw new RecursoNoEncontradoException("No existe un empleado con la cédula " + limpia);
		}
		return cargar(proyectos.idsPorCedulaEmpleado(limpia, solicitud));
	}

	/** Todos los proyectos, ordenados por fecha de inicio. El resultado se guarda en Redis. */
	@Cacheable(cacheNames = CacheConfig.PROYECTOS, key = "#pagina + ':' + #tamano")
	@Transactional(readOnly = true)
	public ProyectoPagina proyectos(int pagina, int tamano) {
		PageRequest solicitud = paginacion(pagina, tamano);
		log.info("Cache miss: consultando la base de datos (proyectos, pagina={}, tamano={})", pagina, tamano);
		return cargar(proyectos.idsPaginados(solicitud));
	}

	private ProyectoPagina cargar(Page<Long> ids) {
		List<ProyectoDto> contenido = ids.isEmpty() ? List.of()
				: proyectos.buscarConEquipo(ids.getContent()).stream().map(ProyectoDto::desde).toList();
		return ProyectoPagina.de(ids, contenido);
	}

	/**
	 * Registra el proyecto y sus asignaciones. Cualquier error revierte todo.
	 * Si se confirma, se vacían las cachés de consultas para no devolver datos desactualizados.
	 */
	@CacheEvict(cacheNames = { CacheConfig.PROYECTOS_POR_EMPLEADO, CacheConfig.PROYECTOS }, allEntries = true)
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

	private static PageRequest paginacion(int pagina, int tamano) {
		if (pagina < 0) {
			throw new DatosInvalidosException("El número de página no puede ser negativo");
		}
		if (tamano < 1 || tamano > TAMANO_MAXIMO) {
			throw new DatosInvalidosException("El tamaño de página debe estar entre 1 y " + TAMANO_MAXIMO);
		}
		return PageRequest.of(pagina, tamano);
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
