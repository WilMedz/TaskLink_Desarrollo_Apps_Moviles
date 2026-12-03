package com.tasklink.backend.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http
    ) throws Exception {

        http
                .csrf(csrf -> csrf.disable())
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(
                                (request, response, exception) ->
                                        response.setStatus(401)
                        )
                )
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/health"
                        ).permitAll()
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/me",
                                "/api/access",
                                "/api/admin/accounts",
                                "/api/admin/courses"
                        ).authenticated()
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/admin/accounts/*"
                        ).authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/admin/courses").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/admin/sections").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/admin/sections").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/admin/teaching-assignments").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/teacher/assignments").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/admin/student-enrollments").authenticated()
                        .anyRequest().denyAll()
                )
                .oauth2ResourceServer(resourceServer ->
                        resourceServer.jwt(Customizer.withDefaults())
                );

        return http.build();
    }
}