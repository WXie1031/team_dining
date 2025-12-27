package com.example.teamdining.service.crawler;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 爬虫监控指标。
 * 使用Micrometer记录爬虫相关的性能指标。
 */
@Component
public class CrawlerMetrics {
    
    private final Counter successCounter;
    private final Counter failureCounter;
    private final Counter blockedCounter;
    private final Counter parseErrorCounter;
    private final Counter networkErrorCounter;
    private final Timer crawlTimer;
    
    // 按错误类型统计
    private final ConcurrentMap<CrawlErrorType, Counter> errorCounters = new ConcurrentHashMap<>();
    
    public CrawlerMetrics(MeterRegistry meterRegistry) {
        // 成功/失败计数器
        this.successCounter = Counter.builder("crawler.requests.success")
                .description("爬虫成功请求数")
                .register(meterRegistry);
        
        this.failureCounter = Counter.builder("crawler.requests.failure")
                .description("爬虫失败请求数")
                .register(meterRegistry);
        
        // 按错误类型统计
        this.blockedCounter = Counter.builder("crawler.errors.blocked")
                .description("爬虫被封禁次数")
                .register(meterRegistry);
        
        this.parseErrorCounter = Counter.builder("crawler.errors.parse")
                .description("爬虫解析错误次数")
                .register(meterRegistry);
        
        this.networkErrorCounter = Counter.builder("crawler.errors.network")
                .description("爬虫网络错误次数")
                .register(meterRegistry);
        
        // 爬取耗时计时器
        this.crawlTimer = Timer.builder("crawler.request.duration")
                .description("爬虫请求耗时")
                .register(meterRegistry);
        
        // 初始化错误类型计数器
        for (CrawlErrorType errorType : CrawlErrorType.values()) {
            errorCounters.put(errorType, Counter.builder("crawler.errors.by.type")
                    .tag("error.type", errorType.name())
                    .description("按错误类型统计的爬虫错误数")
                    .register(meterRegistry));
        }
    }
    
    /**
     * 记录成功请求
     */
    public void recordSuccess() {
        successCounter.increment();
    }
    
    /**
     * 记录失败请求
     */
    public void recordFailure() {
        failureCounter.increment();
    }
    
    /**
     * 记录错误（按类型）
     */
    public void recordError(CrawlErrorType errorType) {
        failureCounter.increment();
        errorCounters.get(errorType).increment();
        
        // 特殊错误类型单独统计
        switch (errorType) {
            case BLOCKED:
                blockedCounter.increment();
                break;
            case PARSE_ERROR:
                parseErrorCounter.increment();
                break;
            case NETWORK_ERROR:
                networkErrorCounter.increment();
                break;
            case CAPTCHA_REQUIRED:
            case NOT_FOUND:
            case UNKNOWN:
                // 这些类型只记录到通用错误计数器
                break;
        }
    }
    
    /**
     * 记录爬取耗时
     */
    public Timer.Sample startTimer() {
        return Timer.start();
    }
    
    /**
     * 停止计时并记录
     */
    public void recordDuration(Timer.Sample sample) {
        sample.stop(crawlTimer);
    }
    
    /**
     * 获取成功率
     */
    public double getSuccessRate() {
        double total = successCounter.count() + failureCounter.count();
        if (total == 0) {
            return 1.0;
        }
        return successCounter.count() / total;
    }
    
    /**
     * 获取失败率
     */
    public double getFailureRate() {
        return 1.0 - getSuccessRate();
    }
}

