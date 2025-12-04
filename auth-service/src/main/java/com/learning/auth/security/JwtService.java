package com.learning.auth.security;

import io.jsonwebtoken.Jwts;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.security.interfaces.RSAPrivateKey;
import java.util.Date;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@AllArgsConstructor
public class JwtService {

    private final PrivateKeyLoader privateKeyLoader;
    private final TokenStorageService tokenStorageService;

    public Mono<String> generateToken(String username, String roles) {
        return Mono.fromCallable(() -> generateTokenInternal(username, roles))
                .subscribeOn(Schedulers.boundedElastic())
                .flatMap(token ->
                        tokenStorageService.saveToken(token, username)
                                .thenReturn(token)
                                .onErrorResume(e -> {
                                    log.error("Failed to save token to storage", e);
                                    return Mono.just(token);
                                })
                );
    }

    private String generateTokenInternal(String username, String roles) {
        RSAPrivateKey privateKey = privateKeyLoader.loadPrivateKey();
        long now = System.currentTimeMillis();
        long expiry = now + 3600000; // 1 hour

        return Jwts.builder()
                .header().add("typ", "JWT").and()
                .subject(username)
                .id(UUID.randomUUID().toString())
                .issuedAt(new Date(now))
                .expiration(new Date(expiry))
                .claims(Map.of("roles", roles.split(",")))
                .signWith(privateKey, Jwts.SIG.RS256)
                .compact();
    }

    public Mono<Boolean> revokeToken(String token) {
        return tokenStorageService.revokeToken(token);
    }
}
