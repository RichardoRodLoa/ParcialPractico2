package com.equipo7.ParcialPractico;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.ExecutionGraphQlService;
import org.springframework.graphql.test.tester.ExecutionGraphQlServiceTester;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.jdbc.core.JdbcTemplate;

/** Pruebas de integración contra PostgreSQL. Borran las tablas: usar solo en una base de pruebas. */
@SpringBootTest
class ProyectoGraphQlTests {

	private static final String REGISTRAR = """
			mutation Registrar($input: ProyectoInput!) {
			  registrarProyecto(input: $input) {
			    id nombre estado fechaInicio
			    asignaciones { rol empleado { cedula nombre } }
			  }
			}
			""";

	private static final String CONSULTAR = """
			query Proyectos($cedula: String!) {
			  proyectosPorEmpleado(cedula: $cedula) { nombre asignaciones { rol empleado { cedula } } }
			}
			""";

	@Autowired
	private ExecutionGraphQlService graphQlService;

	@Autowired
	private JdbcTemplate jdbc;

	private GraphQlTester tester;

	@BeforeEach
	void preparar() {
		jdbc.execute("TRUNCATE asignacion, proyecto, empleado RESTART IDENTITY CASCADE");
		tester = ExecutionGraphQlServiceTester.create(graphQlService);
	}

	@Test
	void registraUnProyectoConSusEmpleados() {
		registrar(proyecto("Portal", "2026-01-15", empleado("100001", "Ana"), empleado("100002", "Luis")))
				.execute()
				.path("registrarProyecto.fechaInicio").entity(String.class).isEqualTo("2026-01-15")
				.path("registrarProyecto.asignaciones[*].empleado.cedula")
				.entityList(String.class).containsExactly("100001", "100002");
	}

	@Test
	void consultaSoloLosProyectosDelEmpleadoConElEquipoCompleto() {
		registrar(proyecto("Segundo", "2026-03-01", empleado("100001", "Ana"), empleado("100002", "Luis")))
				.executeAndVerify();
		registrar(proyecto("Primero", "2026-01-01", empleado("100001", "Ana"))).executeAndVerify();
		registrar(proyecto("Ajeno", "2026-02-01", empleado("100003", "Marta"))).executeAndVerify();

		tester.document(CONSULTAR).variable("cedula", "100001").execute()
				.path("proyectosPorEmpleado[*].nombre").entityList(String.class).containsExactly("Primero", "Segundo")
				.path("proyectosPorEmpleado[1].asignaciones").entityList(Object.class).hasSize(2);

		assertThat(contar("empleado")).isEqualTo(3);
	}

	@Test
	void informaCuandoElEmpleadoNoExiste() {
		esperarError(tester.document(CONSULTAR).variable("cedula", "999999"), "No existe un empleado");
	}

	@Test
	void rechazaFechasIncoherentes() {
		esperarError(registrar(proyecto("Malo", "2027-01-01", empleado("100001", "Ana"))), "fecha de finalización");
		assertThat(contar("proyecto")).isZero();
	}

	@Test
	void rechazaCedulasRepetidasYNoDejaDatosAMedias() {
		esperarError(registrar(proyecto("Malo", "2026-01-01", empleado("100001", "Ana"), empleado("100001", "Ana"))),
				"repetida");
		assertThat(contar("empleado")).isZero();
		assertThat(contar("proyecto")).isZero();
	}

	@Test
	void noSobrescribeUnEmpleadoExistente() {
		registrar(proyecto("Uno", "2026-01-01", empleado("100001", "Ana"))).executeAndVerify();
		esperarError(registrar(proyecto("Dos", "2026-01-01", empleado("100001", "Pedro"))), "ya está registrada");
		assertThat(contar("proyecto")).isEqualTo(1);
	}

	@Test
	void rechazaUnProyectoSinEmpleados() {
		esperarError(registrar(proyecto("Vacío", "2026-01-01")), "al menos un empleado");
	}

	private GraphQlTester.Request<?> registrar(Map<String, Object> input) {
		return tester.document(REGISTRAR).variable("input", input);
	}

	private static void esperarError(GraphQlTester.Request<?> peticion, String fragmento) {
		peticion.execute().errors().satisfy(errores -> {
			assertThat(errores).hasSize(1);
			assertThat(errores.get(0).getMessage()).contains(fragmento);
		});
	}

	private int contar(String tabla) {
		return jdbc.queryForObject("SELECT count(*) FROM " + tabla, Integer.class);
	}

	private static Map<String, Object> proyecto(String nombre, String inicio, Map<?, ?>... empleados) {
		return Map.of("nombre", nombre, "descripcion", "Proyecto de prueba", "fechaInicio", inicio,
				"fechaFin", "2026-12-31", "estado", "ACTIVO", "empleados", List.of(empleados));
	}

	private static Map<String, String> empleado(String cedula, String nombre) {
		return Map.of("cedula", cedula, "nombre", nombre, "apellido", "Pérez", "rol", "Desarrollo");
	}
}
