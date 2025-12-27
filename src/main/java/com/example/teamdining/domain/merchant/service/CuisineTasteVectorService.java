package com.example.teamdining.domain.merchant.service;

import com.example.teamdining.domain.user.model.TasteVector;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 菜系口味向量映射服务
 * 根据菜系特点预设口味向量模板
 */
@Service
public class CuisineTasteVectorService {
    
    private static final Map<String, TasteVector> CUISINE_TASTE_MAP = new HashMap<>();
    
    static {
        // 川菜：低甜、高辣、中咸
        CUISINE_TASTE_MAP.put("川菜", new TasteVector(0.2, 0.9, 0.6));
        CUISINE_TASTE_MAP.put("火锅", new TasteVector(0.2, 0.85, 0.7));
        
        // 湘菜：低甜、高辣、高咸
        CUISINE_TASTE_MAP.put("湘菜", new TasteVector(0.2, 0.9, 0.8));
        
        // 粤菜：中甜、低辣、中咸
        CUISINE_TASTE_MAP.put("粤菜", new TasteVector(0.6, 0.2, 0.5));
        CUISINE_TASTE_MAP.put("港式", new TasteVector(0.6, 0.2, 0.5));
        
        // 江浙菜：高甜、低辣、中咸
        CUISINE_TASTE_MAP.put("江浙菜", new TasteVector(0.8, 0.1, 0.5));
        CUISINE_TASTE_MAP.put("本帮菜", new TasteVector(0.8, 0.1, 0.5));
        
        // 东北菜：中甜、低辣、高咸
        CUISINE_TASTE_MAP.put("东北菜", new TasteVector(0.4, 0.3, 0.8));
        
        // 西北菜：低甜、中辣、高咸
        CUISINE_TASTE_MAP.put("西北菜", new TasteVector(0.2, 0.5, 0.8));
        CUISINE_TASTE_MAP.put("新疆菜", new TasteVector(0.2, 0.5, 0.8));
        
        // 日料：中甜、低辣、中咸
        CUISINE_TASTE_MAP.put("日料", new TasteVector(0.5, 0.1, 0.5));
        CUISINE_TASTE_MAP.put("日本料理", new TasteVector(0.5, 0.1, 0.5));
        
        // 韩料：中甜、中辣、高咸
        CUISINE_TASTE_MAP.put("韩料", new TasteVector(0.5, 0.6, 0.7));
        CUISINE_TASTE_MAP.put("韩国料理", new TasteVector(0.5, 0.6, 0.7));
        
        // 西餐：中甜、低辣、低咸
        CUISINE_TASTE_MAP.put("西餐", new TasteVector(0.6, 0.1, 0.3));
        CUISINE_TASTE_MAP.put("意大利菜", new TasteVector(0.5, 0.2, 0.4));
        
        // 甜品：高甜、低辣、低咸
        CUISINE_TASTE_MAP.put("甜品", new TasteVector(0.9, 0.0, 0.1));
        CUISINE_TASTE_MAP.put("烘焙", new TasteVector(0.9, 0.0, 0.1));
        
        // 烧烤：低甜、中辣、高咸
        CUISINE_TASTE_MAP.put("烧烤", new TasteVector(0.2, 0.6, 0.8));
        
        // 海鲜：低甜、低辣、中咸
        CUISINE_TASTE_MAP.put("海鲜", new TasteVector(0.3, 0.2, 0.6));
        
        // 素食：中甜、低辣、低咸
        CUISINE_TASTE_MAP.put("素食", new TasteVector(0.5, 0.2, 0.3));
        
        // 默认值（中等）
        CUISINE_TASTE_MAP.put("DEFAULT", new TasteVector(0.5, 0.5, 0.5));
    }
    
    /**
     * 根据菜系标签推断口味向量
     */
    public TasteVector inferTasteVector(List<String> cuisineTags) {
        if (cuisineTags == null || cuisineTags.isEmpty()) {
            return CUISINE_TASTE_MAP.get("DEFAULT");
        }
        
        // 尝试匹配第一个菜系标签
        for (String cuisine : cuisineTags) {
            TasteVector vector = CUISINE_TASTE_MAP.get(cuisine);
            if (vector != null) {
                return vector;
            }
            
            // 模糊匹配
            for (Map.Entry<String, TasteVector> entry : CUISINE_TASTE_MAP.entrySet()) {
                if (cuisine.contains(entry.getKey()) || entry.getKey().contains(cuisine)) {
                    return entry.getValue();
                }
            }
        }
        
        // 如果有多个菜系，计算平均值
        if (cuisineTags.size() > 1) {
            return calculateAverageTasteVector(cuisineTags);
        }
        
        return CUISINE_TASTE_MAP.get("DEFAULT");
    }
    
    /**
     * 计算多个菜系的平均口味向量
     */
    private TasteVector calculateAverageTasteVector(List<String> cuisineTags) {
        double totalSweetness = 0;
        double totalSpiciness = 0;
        double totalSaltiness = 0;
        int count = 0;
        
        for (String cuisine : cuisineTags) {
            TasteVector vector = CUISINE_TASTE_MAP.get(cuisine);
            if (vector != null) {
                totalSweetness += vector.getSweetness();
                totalSpiciness += vector.getSpiciness();
                totalSaltiness += vector.getSaltiness();
                count++;
            }
        }
        
        if (count == 0) {
            return CUISINE_TASTE_MAP.get("DEFAULT");
        }
        
        return new TasteVector(
            totalSweetness / count,
            totalSpiciness / count,
            totalSaltiness / count
        );
    }
    
    /**
     * 获取所有支持的菜系列表
     */
    public Set<String> getSupportedCuisines() {
        return CUISINE_TASTE_MAP.keySet();
    }
}
