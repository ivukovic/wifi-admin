package com.ht.wifiadmin.inf.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * HTTP Basic security for the REST API. The two {@code /wifi-parameter} endpoints require authentication;
 * the public paths (Scalar API docs, bundled OpenAPI spec, health probes) come from
 * {@code app.security.public-paths}. Credentials come from {@code spring.security.user.*} (see
 * application.yml) and can be overridden per environment.
 */
@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(ApiSecurityProperties.class)
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, ApiSecurityProperties properties) throws Exception {
        String[] publicPaths = properties.publicPaths().toArray(String[]::new);
        return http
                // Stateless REST API called by services, not browsers — no sessions, no CSRF tokens.
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(publicPaths).permitAll()
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults())
                .build();
    }
}
