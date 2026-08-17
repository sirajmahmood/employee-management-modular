package com.learning.employeemanagement.employee.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    @Async
    public void sendWelcomeEmail(String email) {
        try {
            Thread.sleep(500); // simulate an I/O call to a mail provider
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        log.info("Welcome email sent to {}", email);
    }

    @Scheduled(fixedRate = 300_000)
    public void heartbeat() {
        log.info("Employee service heartbeat");
    }
}
