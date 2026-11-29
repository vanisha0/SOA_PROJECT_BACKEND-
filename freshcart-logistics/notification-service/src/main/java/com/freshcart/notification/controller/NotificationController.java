package com.freshcart.notification.controller;

import com.freshcart.notification.dto.NotificationRequest;
import com.freshcart.notification.model.Notification;
import com.freshcart.notification.repository.NotificationRepository;
import com.freshcart.notification.security.AuthUser;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class NotificationController {

    private static final Logger log = LoggerFactory.getLogger(NotificationController.class);

    private final NotificationRepository repo;

    public NotificationController(NotificationRepository repo) {
        this.repo = repo;
    }

    /** Called by order-service (not routed by the gateway). Stores and logs the notification. */
    @PostMapping("/internal/notifications")
    public ResponseEntity<Notification> create(@Valid @RequestBody NotificationRequest r) {
        Notification n = new Notification();
        n.setUserId(r.userId());
        n.setOrderId(r.orderId());
        n.setType(r.type());
        n.setMessage(r.message());
        log.info("NOTIFY user={} type={} message={}", r.userId(), r.type(), r.message());
        return ResponseEntity.status(HttpStatus.CREATED).body(repo.save(n));
    }

    @GetMapping("/api/notifications/my")
    public List<Notification> mine(@AuthenticationPrincipal AuthUser user) {
        return repo.findByUserIdOrderByCreatedAtDesc(user.userId());
    }
}
