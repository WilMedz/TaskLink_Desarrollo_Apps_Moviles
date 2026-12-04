package com.tasklink.backend.push;

import com.tasklink.backend.security.AcademicAccess;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AcademicNotificationController {
    private final AcademicAccess access;
    private final AcademicNotifications notifications;

    public AcademicNotificationController(AcademicAccess access, AcademicNotifications notifications) {
        this.access = access;
        this.notifications = notifications;
    }

    @PutMapping("/devices")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void register(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Device body) {
        var account = access.requireAccount(jwt);
        notifications.register(account.getUid(), body.fcmToken());
    }

    @DeleteMapping("/devices")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unregister(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Device body) {
        notifications.unregister(jwt.getSubject(), body.fcmToken());
    }

    @GetMapping("/notices")
    public List<AcademicNotifications.Notice> recent(@AuthenticationPrincipal Jwt jwt) {
        var account = access.requireAccount(jwt);
        return notifications.recent(account.getUid(), account.getRole());
    }

    public record Device(@NotBlank @Size(max = 2048) String fcmToken) {}
}
