package com.equipo7.ParcialPractico.graphql;

import graphql.scalars.ExtendedScalars;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.execution.RuntimeWiringConfigurer;

@Configuration
public class GraphQlConfig {

	@Bean
	RuntimeWiringConfigurer escalares() {
		return wiring -> wiring.scalar(ExtendedScalars.Date);
	}
}
