package com.equipo7.ParcialPractico;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.graphql.ExecutionGraphQlService;
import org.springframework.graphql.test.tester.ExecutionGraphQlServiceTester;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.jdbc.core.JdbcTemplate;

import com.equipo7.ParcialPractico.cache.CacheConfig;

/**
 * Pruebas de integración contra PostgreSQL y Redis. Borran las tablas y la caché:
 * usar solo con la base local (docker compose --profile local up -d db redis), nunca contra Supabase en la nube.
 */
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
			query Proyectos($cedula: String!, $pagina: Int! = 0, $tamano: Int! = 10) {
			  proyectosPorEmpleado(cedula: $cedula, pagina: $pagina, tamano: $tamano) {
			    contenido { nombre asignaciones { rol empleado { cedula } } }
			    pagina totalElementos totalPaginas tieneSiguiente tieneAnterior
			  }
			}
			""";

	@Autowired
	private ExecutionGraphQlService graphQlService;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private CacheManager cacheManager;

	private GraphQlTester tester;

	@BeforeEach
	void preparar() {
		jdbc.execute("TRUNCATE asignacion, proyecto, empleado RESTART IDENTITY CASCADE");
		cacheManager.getCacheNames().forEach(nombre -> cacheManager.getCache(nombre).clear());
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
				.path("proyectosPorEmpleado.contenido[*].nombre").entityList(String.class)
				.containsExactly("Primero", "Segundo")
				.path("proyectosPorEmpleado.contenido[1].asignaciones").entityList(Object.class).hasSize(2);

		assertThat(contar("empleado")).isEqualTo(3);
	}

	@Test
	void paginaLosProyectosDelEmpleado() {
		for (int i = 1; i <= 5; i++) {
			registrar(proyecto("P" + i, "2026-01-0" + i, empleado("100001", "Ana"))).executeAndVerify();
		}

		tester.document(CONSULTAR).variable("cedula", "100001").variable("pagina", 1).variable("tamano", 2).execute()
				.path("proyectosPorEmpleado.contenido[*].nombre").entityList(String.class).containsExactly("P3", "P4")
				.path("proyectosPorEmpleado.totalElementos").entity(Integer.class).isEqualTo(5)
				.path("proyectosPorEmpleado.totalPaginas").entity(Integer.class).isEqualTo(3)
				.path("proyectosPorEmpleado.tieneSiguiente").entity(Boolean.class).isEqualTo(true)
				.path("proyectosPorEmpleado.tieneAnterior").entity(Boolean.class).isEqualTo(true);

		tester.document("{ proyectos(pagina: 2, tamano: 2) { contenido { nombre } tieneSiguiente } }").execute()
				.path("proyectos.contenido[*].nombre").entityList(String.class).containsExactly("P5")
				.path("proyectos.tieneSiguiente").entity(Boolean.class).isEqualTo(false);
	}

	@Test
	void rechazaTamanosDePaginaInvalidos() {
		esperarError(tester.document(CONSULTAR).variable("cedula", "100001").variable("tamano", 500),
				"tamaño de página");
		esperarError(tester.document("{ proyectos(pagina: -1) { totalElementos } }"), "página no puede ser negativo");
	}

	@Test
	void guardaLaConsultaEnRedisYLaInvalidaAlRegistrar() {
		registrar(proyecto("Uno", "2026-01-01", empleado("100001", "Ana"))).executeAndVerify();
		Cache cache = cacheManager.getCache(CacheConfig.PROYECTOS_POR_EMPLEADO);

		tester.document(CONSULTAR).variable("cedula", "100001").executeAndVerify();
		assertThat(cache.get("100001:0:10")).isNotNull();

		// Un cambio hecho por fuera de la API no se ve mientras la entrada siga en caché...
		jdbc.update("UPDATE proyecto SET nombre = 'Cambiado'");
		tester.document(CONSULTAR).variable("cedula", "100001").execute()
				.path("proyectosPorEmpleado.contenido[0].nombre").entity(String.class).isEqualTo("Uno");

		// ...pero registrar un proyecto invalida la caché y la siguiente consulta va a la base de datos.
		registrar(proyecto("Dos", "2026-02-01", empleado("100001", "Ana"))).executeAndVerify();
		assertThat(cache.get("100001:0:10")).isNull();
		tester.document(CONSULTAR).variable("cedula", "100001").execute()
				.path("proyectosPorEmpleado.contenido[*].nombre").entityList(String.class)
				.containsExactly("Cambiado", "Dos");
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
