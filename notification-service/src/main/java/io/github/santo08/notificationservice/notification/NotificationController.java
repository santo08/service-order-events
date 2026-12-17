package io.github.santo08.notificationservice.notification;

import java.time.Instant;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping("/api/notifications")
    public List<NotificationDto> recent(@RequestParam(required = false) String accountNumber) {
        return service.recent(accountNumber).stream()
                .map(n -> new NotificationDto(n.getAccountNumber(), n.getMessage(), n.getCreatedAt()))
                .toList();
    }

    public record NotificationDto(String accountNumber, String message, Instant createdAt) {
    }
}
