package com.equipo7.ParcialPractico.dto;

import java.util.List;

import org.springframework.data.domain.Page;

/** Una página de proyectos. Es un tipo concreto para poder guardarlo en Redis como JSON. */
public record ProyectoPagina(
		List<ProyectoDto> contenido,
		int pagina,
		int tamano,
		long totalElementos,
		int totalPaginas,
		boolean tieneSiguiente,
		boolean tieneAnterior) {

	public static ProyectoPagina de(Page<?> pagina, List<ProyectoDto> contenido) {
		return new ProyectoPagina(contenido, pagina.getNumber(), pagina.getSize(), pagina.getTotalElements(),
				pagina.getTotalPages(), pagina.hasNext(), pagina.hasPrevious());
	}
}
