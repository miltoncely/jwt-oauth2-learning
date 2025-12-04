package com.learning.auth.security;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Duration;

@Slf4j
@Service
public class TokenStorageService {

    private final ReactiveRedisTemplate<String, String> activeTokensCache;

    public TokenStorageService(
            @Qualifier("activeTokensCache")
            ReactiveRedisTemplate<String, String> activeTokensCache
    ) {
        this.activeTokensCache = activeTokensCache;
    }
    @TimeLimiter(name = "activeTokensCache", fallbackMethod = "fallbackTimeoutSaveToken")
    @CircuitBreaker(name = "activeTokensCache", fallbackMethod = "fallbackSaveToken")
    public Mono<Boolean> saveToken(String token, String username) {
        return Mono.defer(() -> {
                    log.info("➡️  Intentando guardar token en Redis para usuario: {}", username);
                    return activeTokensCache.opsForValue()
                            .set(token, username, Duration.ofHours(1))
                            .delayElement(Duration.ofSeconds(3))
                            ;
                })
                .doOnSuccess(success ->
                        log.info("✅ Token guardado en Redis para {} (success={})", username, success)
                )
                .doOnError(error ->
                        log.error("❌ Error guardando token en Redis para {}: {}",
                                username, error.getMessage())
                );
    }

    public Mono<Boolean> fallbackSaveToken(String token, String username, Throwable ex) {
        log.error("🚨 FALLBACK activado para usuario: {}. Redis no disponible - causa: {}",
                username, ex.toString());
        return Mono.just(false);
    }

    public Mono<Boolean> fallbackTimeoutSaveToken(String token, String username, Throwable ex) {
        log.error("🚨 FALLBACK por timeout activado para usuario: {}. causa: {}",
                username, ex.toString());
        return Mono.just(false);
    }

    public Mono<Boolean> revokeToken(String token) {
        return Mono.defer(() -> {
                    log.info("➡️  Intentando revocar token: {}", token);
                    return activeTokensCache.opsForValue().delete(token);
                })
                .doOnSuccess(deleted ->
                        log.info("🗑️ Token revocado: {} (deleted={})", token, deleted)
                )
                .doOnError(error ->
                        log.error("❌ Error revocando token {}: {}", token, error.getMessage())
                );
    }
}
