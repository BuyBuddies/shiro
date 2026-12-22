package com.buybuddies.shiro.authorization.security;

import org.springframework.http.HttpMethod;
import org.springframework.beans.factory.annotation.Value;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {
    private final FirebaseAuthenticationFilter firebaseAuthFilter;

    @Value("${spring.h2.console.enabled:false}")
    private boolean h2ConsoleEnabled;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .addFilterBefore(firebaseAuthFilter, UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> {
                    if (h2ConsoleEnabled) {
                        auth.requestMatchers("/h2-console/**").permitAll();
                    }
                    auth.requestMatchers("/error", "/actuator/health").permitAll()
                            .requestMatchers("/api/auth/**").permitAll()

                            // The product catalogue is shared by all users
                            .requestMatchers(HttpMethod.PUT, "/api/grocery-items/**").hasAnyRole("MODERATOR", "ADMIN")
                            .requestMatchers(HttpMethod.DELETE, "/api/grocery-items/**").hasAnyRole("MODERATOR", "ADMIN")

                            //Protected Endpoint, only for authenticated users
                            .requestMatchers("/api/**").authenticated()

                            .anyRequest().denyAll();
                })
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .exceptionHandling(exception ->
                        exception.authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.setContentType("application/json");
                            response.getWriter().write(
                                    String.format("{\"error\": \"Unauthorized\", \"message\": \"%s\"}",
                                            authException.getMessage())
                            );
                        })
                );

        return http.build();
    }
}