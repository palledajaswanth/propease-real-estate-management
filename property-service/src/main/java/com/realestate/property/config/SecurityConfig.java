package com.realestate.property.config;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final InternalKeyFilter internalKeyFilter;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter, InternalKeyFilter internalKeyFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
        this.internalKeyFilter = internalKeyFilter;
    }

    @Bean
    public AuthenticationEntryPoint restAuthenticationEntryPoint() {
        return (request, response, authException) -> {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"message\":\"Authentication required or token is invalid\"}");
        };
    }

    @Bean
    public AccessDeniedHandler restAccessDeniedHandler() {
        return (request, response, accessDeniedException) -> {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json");
            response.getWriter().write("{\"message\":\"Access denied: insufficient permissions\"}");
        };
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(restAuthenticationEntryPoint())
                .accessDeniedHandler(restAccessDeniedHandler())
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                .requestMatchers("/internal/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/uploads/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/properties/my").hasAnyRole("AGENT", "OWNER")
                .requestMatchers("/api/properties/admin/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/properties/featured").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/properties/*/similar").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/properties/*").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/properties/**").hasAnyRole("AGENT", "OWNER")
                .requestMatchers(HttpMethod.PUT, "/api/properties/**").hasAnyRole("AGENT", "OWNER")
                .requestMatchers(HttpMethod.PATCH, "/api/properties/**").hasAnyRole("AGENT", "OWNER")
                .requestMatchers(HttpMethod.DELETE, "/api/properties/*/images/*").hasAnyRole("AGENT", "OWNER")
                .requestMatchers(HttpMethod.DELETE, "/api/properties/*").hasAnyRole("AGENT", "OWNER", "ADMIN")
                .requestMatchers("/api/deals/**").hasAnyRole("AGENT", "OWNER")
                .anyRequest().authenticated()
            )
            .addFilterBefore(internalKeyFilter, UsernamePasswordAuthenticationFilter.class)
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
