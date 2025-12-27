package com.example.teamdining.domain.merchant.service;

import com.example.teamdining.domain.user.model.TasteVector;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 基于关键词的口味向量推断服务
 * 分析商户名称、描述中的关键词来增强口味推断
 */
@Service
public class KeywordBasedTasteInferenceService {
    
    private final CuisineTasteVectorService cuisineTasteVectorService;
    
    // 辣度关键词
    private static final Map<String, Double> SPICY_KEYWORDS = new HashMap<>();
    
    // 甜度关键词
    private static final Map<String, Double> SWEET_KEYWORDS = new HashMap<>();
    
    // 咸度关键词
    private static final Map<String, Double> SALTY_KEYWORDS = new HashMap<>();
    
    static {
        // 辣度关键词
        SPICY_KEYWORDS.put("麻辣", 0.9);
        SPICY_KEYWORDS.put("香辣", 0.8);
        SPICY_KEYWORDS.put("微辣", 0.4);
        SPICY_KEYWORDS.put("不辣", 0.1);
        SPICY_KEYWORDS.put("清淡", 0.1);
        SPICY_KEYWORDS.put("火辣", 0.9);
        SPICY_KEYWORDS.put("爆辣", 0.95);
        
        // 甜度关键词
        SWEET_KEYWORDS.put("甜品", 0.9);
        SWEET_KEYWORDS.put("糖醋", 0.8);
        SWEET_KEYWORDS.put("蜜汁", 0.8);
        SWEET_KEYWORDS.put("清淡", 0.3);
        SWEET_KEYWORDS.put("甜蜜", 0.85);
        SWEET_KEYWORDS.put("甜美", 0.8);
        
        // 咸度关键词
        SALTY_KEYWORDS.put("重口味", 0.9);
        SALTY_KEYWORDS.put("咸香", 0.8);
        SALTY_KEYWORDS.put("清淡", 0.3);
        SALTY_KEYWORDS.put("味重", 0.85);
        SALTY_KEYWORDS.put("口味重", 0.85);
    }
    
    public KeywordBasedTasteInferenceService(CuisineTasteVectorService cuisineTasteVectorService) {
        this.cuisineTasteVectorService = cuisineTasteVectorService;
    }
    
    /**
     * 基于商户信息推断口味向量
     * 混合菜系基础向量(70%)和关键词调整(30%)
     */
    public TasteVector inferFromMerchantInfo(String name, String description, List<String> cuisineTags) {
        // 1. 先基于菜系获取基础向量
        TasteVector baseVector = cuisineTasteVectorService.inferTasteVector(cuisineTags);
        
        // 2. 基于关键词调整
        String text = buildAnalysisText(name, description);
        
        double sweetnessAdjust = analyzeKeywords(text, SWEET_KEYWORDS);
        double spicinessAdjust = analyzeKeywords(text, SPICY_KEYWORDS);
        double saltinessAdjust = analyzeKeywords(text, SALTY_KEYWORDS);
        
        // 3. 混合基础向量和关键词调整（权重：基础70%，关键词30%）
        return new TasteVector(
            baseVector.getSweetness() * 0.7 + sweetnessAdjust * 0.3,
            baseVector.getSpiciness() * 0.7 + spicinessAdjust * 0.3,
            baseVector.getSaltiness() * 0.7 + saltinessAdjust * 0.3
        );
    }
    
    /**
     * 构建分析文本
     */
    private String buildAnalysisText(String name, String description) {
        StringBuilder text = new StringBuilder();
        if (name != null && !name.isEmpty()) {
            text.append(name).append(" ");
        }
        if (description != null && !description.isEmpty()) {
            text.append(description);
        }
        return text.toString().toLowerCase();
    }
    
    /**
     * 分析关键词
     */
    private double analyzeKeywords(String text, Map<String, Double> keywords) {
        for (Map.Entry<String, Double> entry : keywords.entrySet()) {
            if (text.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return 0.5; // 默认中等
    }
}
