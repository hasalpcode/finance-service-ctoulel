package com.hasalp.ctoulel_finance_service.security;

import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final TenantContextFilter tenantContextFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter, TenantContextFilter tenantContextFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.tenantContextFilter = tenantContextFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .exceptionHandling(ex -> ex
                        // 401 → pas authentifié / token invalide
                        .authenticationEntryPoint((request, response, authException) -> {
                                log.warn("DEBUG entryPoint: method={} uri={} auth={} exClass={} exMsg={}",
                                        request.getMethod(), request.getRequestURI(),
                                        SecurityContextHolder.getContext().getAuthentication(),
                                        authException.getClass().getName(), authException.getMessage());
                                response.sendError(
                                        HttpServletResponse.SC_UNAUTHORIZED,
                                        "Token invalide ou utilisateur non authentifié"
                                );
                        })
                        // 403 → authentifié mais pas autorisé (pas ADMIN)
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                                log.warn("DEBUG accessDeniedHandler: method={} uri={} auth={}",
                                        request.getMethod(), request.getRequestURI(),
                                        SecurityContextHolder.getContext().getAuthentication());
                                response.sendError(
                                        HttpServletResponse.SC_FORBIDDEN,
                                        "Accès refusé : rôle COMPTABLE requis"
                                );
                        })
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/versements/**").hasRole("COMPTABLE")
                        .requestMatchers(HttpMethod.DELETE, "/api/versements/**").hasRole("COMPTABLE")
                        .requestMatchers(HttpMethod.POST, "/api/retraits/**").hasRole("COMPTABLE")
                        .requestMatchers(HttpMethod.DELETE, "/api/retraits/**").hasRole("COMPTABLE")
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(tenantContextFilter, JwtAuthenticationFilter.class);

        return http.build();
    }
}
