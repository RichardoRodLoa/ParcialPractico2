package com.equipo7.ParcialPractico.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "asignacion")
public class Asignacion {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "proyecto_id", nullable = false)
	private Proyecto proyecto;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "empleado_id", nullable = false)
	private Empleado empleado;

	@Column(nullable = false, length = 100)
	private String rol;

	protected Asignacion() {
	}

	Asignacion(Proyecto proyecto, Empleado empleado, String rol) {
		this.proyecto = proyecto;
		this.empleado = empleado;
		this.rol = rol;
	}

	public Empleado getEmpleado() {
		return empleado;
	}

	public String getRol() {
		return rol;
	}
}
