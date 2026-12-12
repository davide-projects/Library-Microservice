package com.apulia.authservice.security;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.stereotype.Component;

/**
 * Adapter su Redis del port {@link TokenRevocationStore} (E3).
 *
 * <p>Sostituisce l'adapter JPA quando {@code auth.token.revocation-store=redis}.
 * I refresh token e gli access token revocati vivono in chiavi con TTL
 * allineato alla scadenza naturale, così Redis li espunge da solo e non serve
 * un job di pulizia. Le sessioni attive di un utente sono tracciate in un set
 * per revocarle tutte in un colpo solo (es. riuso di refresh revocato).</p>
 *
 * <p>Nessun token intero viene mai memorizzato: solo {@code jti}, {@code userId}
 * e timestamp. Le credenziali restano fuori.</p>
 */
@Component
@ConditionalOnProperty(name = "auth.token.revocation-store", havingValue = "redis")
public class RedisTokenRevocationStore implements TokenRevocationStore {

    private static final String REFRESH_HASH = "refresh:%s";
    private static final String ACTIVE_REFRESHES_FOR_USER = "user:refreshes:%s";
    private static final String REVOKED_ACCESS = "revoked:access:%s";

    private final RedisOperations<String, String> redis;

    public RedisTokenRevocationStore(RedisOperations<String, String> redis) {
        this.redis = redis;
    }

    @Override
    public void registerRefreshToken(String jti, Integer userId, Instant expiresAt) {

        Duration ttl = Duration.between(Instant.now(), expiresAt);
        if (ttl.isNegative() || ttl.isZero()) {
            return; // gia' scaduto, non serve persisterlo
        }

        String key = refreshKey(jti);
        redis.opsForHash().put(key, "userId", String.valueOf(userId));
        redis.opsForHash().put(key, "expiresAt", expiresAt.toString());
        redis.expire(key, ttl);
        redis.opsForSet().add(userKey(userId), jti);
    }

    @Override
    public Optional<RefreshTokenState> findRefreshToken(String jti) {
        Map<Object, Object> entry = redis.opsForHash().entries(refreshKey(jti));
        if (entry.isEmpty()) {
            return Optional.empty();
        }

        Integer userId = Integer.valueOf(entry.get("userId").toString());
        Instant expiresAt = Instant.parse(entry.get("expiresAt").toString());
        Instant revokedAt = readInstant(entry, "revokedAt");
        Object replaced = entry.get("replacedByJti");
        String replacedByJti = replaced == null ? null : replaced.toString();

        return Optional.of(new RefreshTokenState(jti, userId, expiresAt, revokedAt, replacedByJti));
    }

    @Override
    public void revokeRefreshToken(String jti, Instant revokedAt, String replacedByJti) {
        String key = refreshKey(jti);
        Map<Object, Object> entry = redis.opsForHash().entries(key);
        if (entry.isEmpty()) {
            return;
        }

        redis.opsForHash().put(key, "revokedAt", revokedAt.toString());
        if (replacedByJti != null) {
            redis.opsForHash().put(key, "replacedByJti", replacedByJti);
        }

        // Il token non e' piu' attivo: esce dal set delle sessione aperte dell'utente.
        Object userIdObj = entry.get("userId");
        if (userIdObj != null) {
            redis.opsForSet().remove(userKey(Integer.valueOf(userIdObj.toString())), jti);
        }
    }

    @Override
    public void revokeAllActiveRefreshTokens(Integer userId, Instant revokedAt) {
        Set<String> activeJtis = redis.opsForSet().members(userKey(userId));
        if (activeJtis == null || activeJtis.isEmpty()) {
            return;
        }

        for (String jti : activeJtis) {
            Map<Object, Object> entry = redis.opsForHash().entries(refreshKey(jti));
            if (entry.isEmpty() || entry.containsKey("revokedAt")) {
                continue; // gia' revocato o assente
            }
            redis.opsForHash().put(refreshKey(jti), "revokedAt", revokedAt.toString());
        }

        redis.opsForSet().remove(userKey(userId), activeJtis.toArray(new Object[0]));
    }

    @Override
    public void revokeAccessToken(String jti, Instant expiresAt) {

        Duration ttl = Duration.between(Instant.now(), expiresAt);
        if (ttl.isNegative() || ttl.isZero()) {
            return;
        }

        // Sovrascrittura idempotente: un doppio logout non fallisce.
        redis.opsForValue().set(revokedAccessKey(jti), expiresAt.toString());
        redis.expire(revokedAccessKey(jti), ttl);
    }

    @Override
    public boolean isAccessTokenRevoked(String jti) {
        return Boolean.TRUE.equals(redis.hasKey(revokedAccessKey(jti)));
    }

    /* ------------------------------------------------------------------ */

    private static String refreshKey(String jti) {
        return String.format(REFRESH_HASH, jti);
    }

    private static String revokedAccessKey(String jti) {
        return String.format(REVOKED_ACCESS, jti);
    }

    private static String userKey(Integer userId) {
        return String.format(ACTIVE_REFRESHES_FOR_USER, userId);
    }

    private String keyOf(String jti) {
        return refreshKey(jti);
    }

    private static Instant readInstant(Map<Object, Object> entry, String field) {
        Object value = entry.get(field);
        return value == null ? null : Instant.parse(value.toString());
    }
}
