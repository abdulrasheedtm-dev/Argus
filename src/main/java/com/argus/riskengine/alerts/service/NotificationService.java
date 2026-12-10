package com.argus.riskengine.alerts.service;

import com.argus.riskengine.alerts.model.TransactionDecisionNotification;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {
    private final SimpMessagingTemplate simpMessagingTemplate;

    public NotificationService(SimpMessagingTemplate simpMessagingTemplate) {
        this.simpMessagingTemplate = simpMessagingTemplate;
    }

    public void publishDecision(TransactionDecisionNotification notification) {
        if (notification == null) {
            throw new IllegalArgumentException("Invalid notification");
        }
        simpMessagingTemplate.convertAndSend("/topic/decisions", notification);
    }
}
