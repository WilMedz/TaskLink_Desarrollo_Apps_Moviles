package com.tasklink.backend.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import jakarta.servlet.DispatcherType;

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
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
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
                        .requestMatchers(HttpMethod.GET, "/api/student/sections").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/teacher/tasks").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/teacher/tasks").authenticated()
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/teacher/tasks/*/submissions",
                                "/api/teacher/tasks/*/submissions/*/attachment"
                        ).authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/teacher/tasks/*/submissions/*/grade").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/student/tasks").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/student/tasks/*/submissions").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/student/tasks/*/submission").authenticated()
                        .anyRequest().denyAll()
                )
                .oauth2ResourceServer(resourceServer ->
                        resourceServer.jwt(Customizer.withDefaults())
                );

        return http.build();
    }
}
