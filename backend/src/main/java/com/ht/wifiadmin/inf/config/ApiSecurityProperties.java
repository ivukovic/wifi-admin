package com.ht.wifiadmin.inf.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Security configuration bound from {@code app.security.*}.
 *
 * @param publicPaths request path patterns that stay reachable without authentication (Scalar docs, the
 *                    OpenAPI spec, health probes). Fail-secure: if left unset, nothing is public.
 */
@ConfigurationProperties(prefix = "app.security")
public record ApiSecurityProperties(List<String> publicPaths) {

    public ApiSecurityProperties {
        publicPaths = publicPaths == null ? List.of() : List.copyOf(publicPaths);
    }
}
