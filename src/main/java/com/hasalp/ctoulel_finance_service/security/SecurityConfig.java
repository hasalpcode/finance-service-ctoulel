package com.hasalp.ctoulel_finance_service.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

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
                                response.setStatus(401);
                                response.setCharacterEncoding("UTF-8");
                                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                                response.getWriter().write(
                                        "{\"message\":\"Token invalide ou utilisateur non authentifié\"}"
                                );
                        })
                        // 403 → authentifié mais pas autorisé (pas COMPTABLE)
                        //
                        // Note: on ecrit la reponse directement (setStatus +
                        // getWriter) plutot que response.sendError(). sendError()
                        // declenche un forward interne Spring Boot vers /error,
                        // qui retraverse la chaine de securite ; JwtAuthenticationFilter
                        // (OncePerRequestFilter) ne se reexecute pas sur ce forward,
                        // donc plus aucune authentification n'est presente, /error
                        // echoue sur anyRequest().authenticated(), et le vrai 403
                        // se retrouve ecrase par un 401 "non authentifie".
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                                response.setStatus(403);
                                response.setCharacterEncoding("UTF-8");
                                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                                response.getWriter().write(
                                        "{\"message\":\"Accès refusé : rôle COMPTABLE requis\"}"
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
