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
                                "/api/admin/courses"
                        ).authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/admin/courses/*").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/api/admin/courses/*").authenticated()
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/admin/accounts/**"
                        ).authenticated()
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/admin/accounts/**"
                        ).authenticated()
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/admin/accounts/**"
                        ).authenticated()
                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/admin/accounts/**"
                        ).authenticated()
                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/admin/accounts/**"
                        ).authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/devices").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/api/devices").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/notices", "/api/admin/student-enrollments").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/admin/courses").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/admin/sections").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/admin/sections").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/admin/teaching-assignments").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/admin/teaching-assignments").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/admin/teaching-assignments/*/schedule",
                                "/api/student/schedule", "/api/teacher/schedule").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/admin/teaching-assignments/*/schedule")
                                .authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/admin/teaching-assignments/*/schedule/*")
                                .authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/api/admin/teaching-assignments/*/schedule/*")
                                .authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/teacher/assignments").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/admin/student-enrollments").authenticated()
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/student/sections",
                                "/api/student/assignments"
                        ).authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/teacher/tasks").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/teacher/tasks").authenticated()
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/teacher/tasks/*/submissions",
                                "/api/teacher/tasks/*/submissions/*/attachment"
                        ).authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/teacher/tasks/*/submissions/*/grade").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/api/teacher/tasks/*/submissions/*/grade").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/student/tasks").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/student/tasks/*/submissions").authenticated()
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/student/tasks/*/submission",
                                "/api/student/tasks/*/submission/attachment"
                        ).authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/admin/guardian-links", "/api/admin/incidents",
                                "/api/admin/audit-logs", "/api/admin/dashboard",
                                "/api/tutor/students", "/api/tutor/notices", "/api/tutor/students/*/attendance",
                                "/api/tutor/students/*/incidents", "/api/tutor/students/*/dashboard",
                                "/api/student/attendance", "/api/student/grades", "/api/student/materials",
                                "/api/student/materials/*/download",
                                "/api/teacher/teaching-assignments/*/students",
                                "/api/teacher/teaching-assignments/*/guardian-notices",
                                "/api/teacher/teaching-assignments/*/attendance",
                                "/api/teacher/teaching-assignments/*/incidents",
                                "/api/teacher/teaching-assignments/*/justifications",
                                "/api/teacher/teaching-assignments/*/attendance/*/justification/evidence",
                                "/api/teacher/teaching-assignments/*/materials",
                                "/api/teacher/teaching-assignments/*/dashboard").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/admin/guardian-links",
                                "/api/tutor/attendance/*/justification",
                                "/api/teacher/teaching-assignments/*/guardian-notices",
                                "/api/teacher/teaching-assignments/*/attendance",
                                "/api/teacher/teaching-assignments/*/incidents",
                                "/api/teacher/teaching-assignments/*/materials").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/tutor/notices/*/read",
                                "/api/teacher/teaching-assignments/*/attendance/*",
                                "/api/teacher/teaching-assignments/*/incidents/*",
                                "/api/teacher/teaching-assignments/*/attendance/*/justification/approve").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/api/admin/guardian-links/*",
                                "/api/teacher/teaching-assignments/*/attendance/*",
                                "/api/teacher/teaching-assignments/*/incidents/*",
                                "/api/teacher/teaching-assignments/*/materials/*").authenticated()
                        .anyRequest().denyAll()
                )
                .oauth2ResourceServer(resourceServer ->
                        resourceServer.jwt(Customizer.withDefaults())
                );

        return http.build();
    }
}
