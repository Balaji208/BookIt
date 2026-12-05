package com.bookit.backend.config;

import com.bookit.backend.security.AuthEntryPoint;
import com.bookit.backend.security.JwtAuthenticationFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableMethodSecurity
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private AuthEntryPoint authEntryPoint;

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
                .csrf(csrf -> csrf.disable())

                .exceptionHandling(exception -> exception
                        // 401 Unauthorized: Triggers when user has NO valid token/identity
                        .authenticationEntryPoint(authEntryPoint)

                        // 403 Forbidden: Triggers when authenticated user lacks required permissions
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                            String userRoles = (auth != null) ? auth.getAuthorities().toString() : "NONE";

                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.setContentType("application/json");
                            response.getWriter().write("""
                                    {
                                        "status": 403,
                                        "error": "Forbidden",
                                        "path": "%s",
                                        "roles": "%s",
                                        "message": "Access Denied: %s"
                                    }
                                """.formatted(
                                    request.getRequestURI(),
                                    userRoles,
                                    accessDeniedException.getMessage()
                            ));
                        })
                )

                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                .authorizeHttpRequests(auth -> auth
                        // 1. Authentication Endpoints
                        .requestMatchers("/api/*/auth/**").permitAll()

                        // 2. Public Read APIs (GET)
                        .requestMatchers(HttpMethod.GET, "/api/*/movies", "/api/*/movies/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/*/theatres", "/api/*/theatres/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/*/screens", "/api/*/screens/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/*/seats", "/api/*/seats/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/*/shows", "/api/*/shows/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/**").permitAll()
                        // 3. Customer & Shared Booking/Payment Operations
                        .requestMatchers(HttpMethod.GET, "/api/*/bookings", "/api/*/bookings/**").hasAnyRole("CUSTOMER", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/*/bookings", "/api/*/bookings/**").hasAnyRole("CUSTOMER", "ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/*/bookings", "/api/*/bookings/**").hasAnyRole("CUSTOMER", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/*/payments", "/api/*/payments/**").hasAnyRole("CUSTOMER", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/*/payments", "/api/*/payments/**").hasAnyRole("CUSTOMER", "ADMIN")

                        // 4. Admin Management Operations
                        .requestMatchers(HttpMethod.GET, "/api/*/users", "/api/*/users/**").hasRole("ADMIN")
                        .requestMatchers("/api/*/movies/**").hasRole("ADMIN")
                        .requestMatchers("/api/*/theatres/**").hasRole("ADMIN")
                        .requestMatchers("/api/*/screens/**").hasRole("ADMIN")
                        .requestMatchers("/api/*/seats/**").hasRole("ADMIN")
                        .requestMatchers("/api/*/shows/**").hasRole("ADMIN")
                        .requestMatchers("/api/*/user/**").hasRole("ADMIN")


                        // 5. Error Endpoint & Secure Fallback
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated()
                );

        http.addFilterBefore(
                jwtAuthenticationFilter,
                UsernamePasswordAuthenticationFilter.class
        );

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }
}
