package com.equipo7.ParcialPractico.cache;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.BatchStrategies;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

import com.equipo7.ParcialPractico.dto.ProyectoPagina;

/**
 * Caché en Redis para las consultas paginadas. Los valores se guardan como JSON legible
 * (se pueden ver con redis-cli) y expiran según app.cache.ttl.
 */
@Configuration
@EnableCaching
public class CacheConfig {

	public static final String PROYECTOS_POR_EMPLEADO = "proyectosPorEmpleado";
	public static final String PROYECTOS = "proyectos";

	@Bean
	RedisCacheManager cacheManager(RedisConnectionFactory conexion, @Value("${app.cache.ttl:10m}") Duration ttl) {
		RedisCacheConfiguration paginas = RedisCacheConfiguration.defaultCacheConfig()
				.entryTtl(ttl)
				.disableCachingNullValues()
				.serializeValuesWith(SerializationPair.fromSerializer(
						new JacksonJsonRedisSerializer<>(ProyectoPagina.class)));

		RedisCacheWriter escritor = RedisCacheWriter.create(conexion, config -> config
				// SCAN en vez de KEYS al invalidar, para no bloquear Redis.
				.batchStrategy(BatchStrategies.scan(500))
				// Escrituras síncronas: sin esto, @CacheEvict(allEntries = true) puede vaciar la caché
				// en segundo plano y una consulta inmediata devolvería datos desactualizados.
				.immediateWrites()
				// Aciertos y fallos para Micrometer/Prometheus (cache_gets_total).
				.collectStatistics());

		return RedisCacheManager.builder(escritor)
				.cacheDefaults(paginas)
				// Se crean al arrancar para que Micrometer publique sus métricas desde el inicio.
				.withCacheConfiguration(PROYECTOS_POR_EMPLEADO, paginas)
				.withCacheConfiguration(PROYECTOS, paginas)
				// Las invalidaciones se aplican solo si la transacción se confirma.
				.transactionAware()
				.build();
	}
}
