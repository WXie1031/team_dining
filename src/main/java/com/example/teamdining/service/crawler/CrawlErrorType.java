package com.example.teamdining.service.crawler;

/**
 * 爬虫错误类型枚举。
 * 用于区分不同类型的错误，以便采取不同的处理策略。
 */
public enum CrawlErrorType {
    /**
     * 网络错误（可重试）
     * 如：连接超时、网络中断等
     */
    NETWORK_ERROR,
    
    /**
     * 解析错误（可能需要调整选择器）
     * 如：HTML结构变化、选择器失效等
     */
    PARSE_ERROR,
    
    /**
     * 被封禁（需要更换IP或等待）
     * 如：IP被封、请求被拒绝等
     */
    BLOCKED,
    
    /**
     * 数据不存在
     * 如：商户已下架、页面404等
     */
    NOT_FOUND,
    
    /**
     * 验证码或人机验证
     * 需要人工介入处理
     */
    CAPTCHA_REQUIRED,
    
    /**
     * 未知错误
     */
    UNKNOWN
}

