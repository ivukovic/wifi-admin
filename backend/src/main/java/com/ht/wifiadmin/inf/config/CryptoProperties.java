package com.ht.wifiadmin.inf.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Encryption configuration ({@code app.crypto.*}) for at-rest protection of the stored WiFi password.
 *
 * @param secret AES key material — must be 16, 24 or 32 bytes (32 chars = AES-256). Override per environment.
 */
@ConfigurationProperties(prefix = "app.crypto")
public record CryptoProperties(String secret) {
}
