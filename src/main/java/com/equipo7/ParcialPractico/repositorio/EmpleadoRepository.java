package com.equipo7.ParcialPractico.repositorio;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.equipo7.ParcialPractico.modelo.Empleado;

public interface EmpleadoRepository extends JpaRepository<Empleado, Long> {

	Optional<Empleado> findByCedula(String cedula);

	boolean existsByCedula(String cedula);
}
