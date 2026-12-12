package com.apulia.authservice.security;

import com.apulia.authservice.model.User;
import com.apulia.authservice.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Test dell'adapter Redis del port di revoca (E3).
 *
 * <p>{@link RedisOperations} e' un'interfaccia ed e' mockata: nessun server Redis
 * e' richiesto, quindi i test girano senza infrastruttura esterna.</p>
 */
class RedisTokenRevocationStoreTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant EXPIRES_AT = Instant.now().plusSeconds(3600);

    @Test
    void registerRefreshTokenPersistsFieldsAndUserSession() {
        RedisOperations<String, String> redis = mock(RedisOperations.class);
        HashOperations<String, Object, Object> hash = mock(HashOperations.class);
        SetOperations<String, String> set = mock(SetOperations.class);

        when(redis.opsForHash()).thenReturn(hash);
        when(redis.opsForSet()).thenReturn(set);

        RedisTokenRevocationStore store = new RedisTokenRevocationStore(redis);
        store.registerRefreshToken("refresh-1", 7, EXPIRES_AT);

        verify(hash).put(eq("refresh:refresh-1"), eq("userId"), eq("7"));
        verify(hash).put(eq("refresh:refresh-1"), eq("expiresAt"), eq(EXPIRES_AT.toString()));
        verify(redis).expire(eq("refresh:refresh-1"), any(Duration.class));
        verify(set).add(eq("user:refreshes:7"), eq("refresh-1"));
    }

    @Test
    void findRefreshTokenReturnsEmptyForAnUnknownJti() {
        RedisOperations<String, String> redis = mock(RedisOperations.class);
        HashOperations<String, Object, Object> hash = mock(HashOperations.class);
        when(redis.opsForHash()).thenReturn(hash);
        when(hash.entries(anyString())).thenReturn(Map.of());

        RedisTokenRevocationStore store = new RedisTokenRevocationStore(redis);
        assertThat(store.findRefreshToken("missing")).isEmpty();
    }

    @Test
    void findRefreshTokenMapsAnActiveState() {
        RedisOperations<String, String> redis = mock(RedisOperations.class);
        HashOperations<String, Object, Object> hash = mock(HashOperations.class);
        when(redis.opsForHash()).thenReturn(hash);

        Map<Object, Object> entry = new HashMap<>();
        entry.put("userId", "7");
        entry.put("expiresAt", EXPIRES_AT.toString());
        when(hash.entries(eq("refresh:refresh-1"))).thenReturn(entry);

        RedisTokenRevocationStore store = new RedisTokenRevocationStore(redis);
        RefreshTokenState state = store.findRefreshToken("refresh-1").orElseThrow();

        assertThat(state.jti()).isEqualTo("refresh-1");
        assertThat(state.userId()).isEqualTo(7);
        assertThat(state.expiresAt()).isEqualTo(EXPIRES_AT);
        assertThat(state.revokedAt()).isNull();
        assertThat(state.replacedByJti()).isNull();
    }

    @Test
    void revokeRefreshTokenStoresTimestampAndRemovesFromUserSession() {
        RedisOperations<String, String> redis = mock(RedisOperations.class);
        HashOperations<String, Object, Object> hash = mock(HashOperations.class);
        SetOperations<String, String> set = mock(SetOperations.class);
        when(redis.opsForHash()).thenReturn(hash);
        when(redis.opsForSet()).thenReturn(set);

        Map<Object, Object> entry = new HashMap<>();
        entry.put("userId", "7");
        entry.put("expiresAt", EXPIRES_AT.toString());
        when(hash.entries(eq("refresh:refresh-1"))).thenReturn(entry);

        RedisTokenRevocationStore store = new RedisTokenRevocationStore(redis);
        store.revokeRefreshToken("refresh-1", NOW, "refresh-2");

        verify(hash).put(eq("refresh:refresh-1"), eq("revokedAt"), eq(NOW.toString()));
        verify(hash).put(eq("refresh:refresh-1"), eq("replacedByJti"), eq("refresh-2"));
        verify(set).remove(eq("user:refreshes:7"), eq("refresh-1"));
    }

    @Test
    void revokeAllActiveRefreshTokensTouchesOnlyActiveTokensOfThatUser() {
        RedisOperations<String, String> redis = mock(RedisOperations.class);
        HashOperations<String, Object, Object> hash = mock(HashOperations.class);
        SetOperations<String, String> set = mock(SetOperations.class);
        when(redis.opsForHash()).thenReturn(hash);
        when(redis.opsForSet()).thenReturn(set);

        when(set.members(eq("user:refreshes:7"))).thenReturn(Set.of("active-1", "active-2", "already-revoked"));

        Map<Object, Object> active = new HashMap<>();
        active.put("userId", "7");
        active.put("expiresAt", EXPIRES_AT.toString());
        Map<Object, Object> revoked = new HashMap<>();
        revoked.put("userId", "7");
        revoked.put("expiresAt", EXPIRES_AT.toString());
        revoked.put("revokedAt", NOW.toString());

        when(hash.entries(eq("refresh:active-1"))).thenReturn(active);
        when(hash.entries(eq("refresh:active-2"))).thenReturn(active);
        when(hash.entries(eq("refresh:already-revoked"))).thenReturn(revoked);

        Instant cascadeAt = NOW.plusSeconds(60);
        RedisTokenRevocationStore store = new RedisTokenRevocationStore(redis);
        store.revokeAllActiveRefreshTokens(7, cascadeAt);

        // solo i due attivi vengono marcati revocati
        verify(hash).put(eq("refresh:active-1"), eq("revokedAt"), eq(cascadeAt.toString()));
        verify(hash).put(eq("refresh:active-2"), eq("revokedAt"), eq(cascadeAt.toString()));
        // gia' revocato non viene toccato
        verify(hash, org.mockito.Mockito.never())
                .put(eq("refresh:already-revoked"), eq("revokedAt"), anyString());
        // il set delle sessione viene svuotato
        verify(set).remove(eq("user:refreshes:7"), any(Object[].class));
    }

    @Test
    void revokeAccessTokenInsertsBlacklistEntryWithTtl() {
        RedisOperations<String, String> redis = mock(RedisOperations.class);
        ValueOperations<String, String> value = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(value);

        RedisTokenRevocationStore store = new RedisTokenRevocationStore(redis);
        store.revokeAccessToken("access-1", EXPIRES_AT);

        verify(value).set(eq("revoked:access:access-1"), eq(EXPIRES_AT.toString()));
        verify(redis).expire(eq("revoked:access:access-1"), any(Duration.class));
    }

    @Test
    void revokeAccessTokenIsIdempotent() {
        RedisOperations<String, String> redis = mock(RedisOperations.class);
        ValueOperations<String, String> value = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(value);

        RedisTokenRevocationStore store = new RedisTokenRevocationStore(redis);
        store.revokeAccessToken("access-1", EXPIRES_AT);
        store.revokeAccessToken("access-1", EXPIRES_AT);

        verify(value, org.mockito.Mockito.times(2))
                .set(eq("revoked:access:access-1"), eq(EXPIRES_AT.toString()));
        verify(redis, org.mockito.Mockito.times(2))
                .expire(eq("revoked:access:access-1"), any(Duration.class));
    }

    @Test
    void isAccessTokenRevokedAnswersFromRedis() {
        RedisOperations<String, String> redis = mock(RedisOperations.class);
        when(redis.hasKey(eq("revoked:access:access-1"))).thenReturn(true);
        when(redis.hasKey(eq("revoked:access:missing"))).thenReturn(false);

        RedisTokenRevocationStore store = new RedisTokenRevocationStore(redis);
        assertThat(store.isAccessTokenRevoked("access-1")).isTrue();
        assertThat(store.isAccessTokenRevoked("missing")).isFalse();
    }

    /* ------------------------------------------------------------------ */
    // Fallback: Redis non disponibile

    @Test
    void findRefreshTokenReturnsEmptyWhenRedisIsDown() {
        RedisOperations<String, String> redis = mock(RedisOperations.class);
        HashOperations<String, Object, Object> hash = mock(HashOperations.class);
        when(redis.opsForHash()).thenReturn(hash);
        when(hash.entries(anyString())).thenThrow(new RuntimeException("redis down"));

        RedisTokenRevocationStore store = new RedisTokenRevocationStore(redis);
        assertThat(store.findRefreshToken("any-jti")).isEmpty();
    }

    @Test
    void isAccessTokenRevokedReturnsFalseWhenRedisIsDown() {
        RedisOperations<String, String> redis = mock(RedisOperations.class);
        when(redis.hasKey(anyString())).thenThrow(new RuntimeException("redis down"));

        RedisTokenRevocationStore store = new RedisTokenRevocationStore(redis);
        assertThat(store.isAccessTokenRevoked("any-jti")).isFalse();
    }

    @Test
    void revokeAccessTokenDoesNotThrowWhenRedisIsDown() {
        RedisOperations<String, String> redis = mock(RedisOperations.class);
        ValueOperations<String, String> value = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(value);
        doThrow(new RuntimeException("redis down")).when(value).set(anyString(), anyString());

        RedisTokenRevocationStore store = new RedisTokenRevocationStore(redis);
        // non deve lanciare eccezione: fallback attivo
        store.revokeAccessToken("any-jti", EXPIRES_AT);
    }

    @Test
    void registerRefreshTokenDoesNotThrowWhenRedisIsDown() {
        RedisOperations<String, String> redis = mock(RedisOperations.class);
        HashOperations<String, Object, Object> hash = mock(HashOperations.class);
        SetOperations<String, String> set = mock(SetOperations.class);
        when(redis.opsForHash()).thenReturn(hash);
        when(redis.opsForSet()).thenReturn(set);
        doThrow(new RuntimeException("redis down")).when(hash).put(anyString(), anyString(), anyString());

        RedisTokenRevocationStore store = new RedisTokenRevocationStore(redis);
        store.registerRefreshToken("any-jti", 7, EXPIRES_AT);
    }
}
