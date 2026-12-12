package com.apulia.apigateway.ratelimit;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

/**
 * Configurazione di valutazione per Bucket4j su Redis (Fase E4).
 *
 * <p>Attivabile con {@code bucket4j.redis.enabled=true}. Quando attiva,
 * fornirebbe un {@code Bucket} condiviso su Redis invece della mappa
 * locale in memoria di {@link RateLimiterFilter}, permettendo al rate
 * limit di essere condiviso tra piu' istanze del gateway.</p>
 *
 * <p>E' uno scheletro di valutazione: l'implementazione effettiva
 * richiederebbe l'integrazione di {@code bucket4j-redis} con un client
 * Redis (Lettuce/Jedis) e la riscrittura parziale di
 * {@link RateLimiterFilter} per prelevare i bucket da Redis. Lasciata
 * disattivata per non modificare il comportamento attuale del rate
 * limiting.</p>
 */
@Configuration
@ConditionalOnProperty(name = "bucket4j.redis.enabled", havingValue = "true")
public class RedisBucket4jConfiguration {

    // Placeholder per l'integrazione futura di bucket4j-redis.
    // Nessun bean viene esposto finche' la proprieta' non e' abilitata.
}
