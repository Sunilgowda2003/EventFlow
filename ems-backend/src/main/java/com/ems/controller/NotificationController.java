package com.ems.controller;

import com.ems.entity.Notification;
import com.ems.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationRepository notificationRepository;

    @GetMapping
    public ResponseEntity<List<Notification>> getMyNotifications(Authentication auth) {
        return ResponseEntity.ok(notificationRepository.findTop10ByUserEmailOrderByIdDesc(auth.getName()));
    }

    @PutMapping("/mark-read")
    public ResponseEntity<Void> markAllRead(Authentication auth) {
        List<Notification> list = notificationRepository.findTop10ByUserEmailOrderByIdDesc(auth.getName());
        list.forEach(n -> n.setReadFlag(true));
        notificationRepository.saveAll(list);
        return ResponseEntity.ok().build();
    }
}