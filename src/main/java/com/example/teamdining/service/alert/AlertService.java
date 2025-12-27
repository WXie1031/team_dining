package com.example.teamdining.service.alert;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 告警服务。
 * 用于发送系统告警通知（支持多种通知方式）。
 */
@Service
public class AlertService {
    
    private static final Logger logger = LoggerFactory.getLogger(AlertService.class);
    
    @Value("${app.alert.enabled:true}")
    private boolean alertEnabled;
    
    @Value("${app.alert.webhook.url:}")
    private String webhookUrl;
    
    @Value("${app.alert.email.enabled:false}")
    private boolean emailEnabled;
    
    @Value("${app.alert.email.recipients:}")
    private String emailRecipients;
    
    // 告警历史记录（避免重复告警）
    private final List<AlertRecord> recentAlerts = new ArrayList<>();
    private static final int MAX_RECENT_ALERTS = 100;
    
    /**
     * 发送告警
     */
    public void sendAlert(String message, AlertLevel level) {
        if (!alertEnabled) {
            logger.debug("告警功能已禁用，忽略告警: {}", message);
            return;
        }
        
        // 检查是否重复告警（相同消息在5分钟内不重复发送）
        if (isDuplicateAlert(message)) {
            logger.debug("检测到重复告警，忽略: {}", message);
            return;
        }
        
        AlertRecord record = new AlertRecord(message, level, System.currentTimeMillis());
        recentAlerts.add(record);
        
        // 限制历史记录大小
        if (recentAlerts.size() > MAX_RECENT_ALERTS) {
            recentAlerts.remove(0);
        }
        
        // 记录告警日志
        logAlert(record);
        
        // 根据级别决定是否发送通知
        if (level == AlertLevel.CRITICAL || level == AlertLevel.WARNING) {
            sendNotification(record);
        }
    }
    
    /**
     * 检查是否重复告警
     */
    private boolean isDuplicateAlert(String message) {
        long now = System.currentTimeMillis();
        long fiveMinutesAgo = now - 5 * 60 * 1000;
        
        return recentAlerts.stream()
                .anyMatch(record -> record.getMessage().equals(message) 
                        && record.getTimestamp() > fiveMinutesAgo);
    }
    
    /**
     * 记录告警日志
     */
    private void logAlert(AlertRecord record) {
        String logMessage = String.format("[告警] [%s] %s", record.getLevel(), record.getMessage());
        
        switch (record.getLevel()) {
            case CRITICAL:
                logger.error(logMessage);
                break;
            case WARNING:
                logger.warn(logMessage);
                break;
            case INFO:
                logger.info(logMessage);
                break;
        }
    }
    
    /**
     * 发送通知（Webhook、邮件等）
     */
    private void sendNotification(AlertRecord record) {
        // 发送Webhook通知
        if (webhookUrl != null && !webhookUrl.isEmpty()) {
            sendWebhookNotification(record);
        }
        
        // 发送邮件通知
        if (emailEnabled && emailRecipients != null && !emailRecipients.isEmpty()) {
            sendEmailNotification(record);
        }
    }
    
    /**
     * 发送Webhook通知（钉钉、企业微信等）
     */
    private void sendWebhookNotification(AlertRecord record) {
        try {
            // 这里可以实现具体的Webhook发送逻辑
            // 例如：发送到钉钉、企业微信、Slack等
            logger.info("发送Webhook告警: {}", record.getMessage());
            // TODO: 实现具体的HTTP请求发送逻辑
        } catch (Exception e) {
            logger.error("发送Webhook告警失败", e);
        }
    }
    
    /**
     * 发送邮件通知
     */
    private void sendEmailNotification(AlertRecord record) {
        try {
            // 这里可以实现具体的邮件发送逻辑
            logger.info("发送邮件告警: {}", record.getMessage());
            // TODO: 实现具体的邮件发送逻辑
        } catch (Exception e) {
            logger.error("发送邮件告警失败", e);
        }
    }
    
    /**
     * 告警级别
     */
    public enum AlertLevel {
        INFO,       // 信息
        WARNING,    // 警告
        CRITICAL    // 严重
    }
    
    /**
     * 告警记录
     */
    private static class AlertRecord {
        private final String message;
        private final AlertLevel level;
        private final long timestamp;
        
        public AlertRecord(String message, AlertLevel level, long timestamp) {
            this.message = message;
            this.level = level;
            this.timestamp = timestamp;
        }
        
        public String getMessage() {
            return message;
        }
        
        public AlertLevel getLevel() {
            return level;
        }
        
        public long getTimestamp() {
            return timestamp;
        }
    }
}

