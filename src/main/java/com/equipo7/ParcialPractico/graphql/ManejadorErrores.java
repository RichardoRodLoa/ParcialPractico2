package com.equipo7.ParcialPractico.graphql;

import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.graphql.data.method.annotation.GraphQlExceptionHandler;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.web.bind.annotation.ControllerAdvice;

import com.equipo7.ParcialPractico.servicio.DatosInvalidosException;
import com.equipo7.ParcialPractico.servicio.RecursoNoEncontradoException;

/** Traduce las excepciones del negocio al arreglo "errors" de la respuesta GraphQL. */
@ControllerAdvice
public class ManejadorErrores {

	@GraphQlExceptionHandler
	public GraphQLError datosInvalidos(DatosInvalidosException ex, DataFetchingEnvironment env) {
		return error(env, ErrorType.BAD_REQUEST, ex.getMessage());
	}

	@GraphQlExceptionHandler
	public GraphQLError noEncontrado(RecursoNoEncontradoException ex, DataFetchingEnvironment env) {
		return error(env, ErrorType.NOT_FOUND, ex.getMessage());
	}

	@GraphQlExceptionHandler
	public GraphQLError conflicto(DataIntegrityViolationException ex, DataFetchingEnvironment env) {
		return error(env, ErrorType.BAD_REQUEST,
				"Los datos entran en conflicto con un registro existente. Intente de nuevo.");
	}

	private static GraphQLError error(DataFetchingEnvironment env, ErrorType tipo, String mensaje) {
		return GraphqlErrorBuilder.newError(env).errorType(tipo).message(mensaje).build();
	}
}
