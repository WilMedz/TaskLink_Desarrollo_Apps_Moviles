package com.tasklink.backend.push;

import com.google.auth.oauth2.ServiceAccountCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
public class FirebaseAdminConfiguration {

    @Bean(destroyMethod = "delete")
    @Conditional(CredentialsConfigured.class)
    FirebaseApp taskLinkFirebase(
            @Value("${app.firebase.project-id}") String project,
            @Value("${app.firebase.service-account-file}") String file
    ) throws IOException {
        try (var stream = Files.newInputStream(Path.of(file))) {
            var credentials = ServiceAccountCredentials.fromStream(stream);
            if (!project.equals(credentials.getProjectId())) {
                throw new IllegalStateException("La cuenta de servicio pertenece a otro proyecto Firebase.");
            }
            return FirebaseApp.initializeApp(FirebaseOptions.builder()
                    .setProjectId(project)
                    .setCredentials(credentials)
                    .setConnectTimeout(5000)
                    .setReadTimeout(5000)
                    .build(), "tasklink-backend");
        }
    }
    static class CredentialsConfigured implements Condition {
        @Override
        public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
            return !context.getEnvironment().getProperty("app.firebase.service-account-file", "").isBlank();
        }
    }
}
