package com.example.teamdining.service.validator;

import com.example.teamdining.domain.merchant.model.Merchant;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 商户数据校验器。
 * 校验商户数据的完整性和有效性。
 */
@Component
public class MerchantValidator {
    
    /**
     * 校验商户数据
     */
    public ValidationResult validate(Merchant merchant) {
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        
        // 必填字段检查
        if (merchant == null) {
            errors.add("商户对象为空");
            return new ValidationResult(errors, warnings);
        }
        
        if (merchant.getId() == null || merchant.getId().trim().isEmpty()) {
            errors.add("商户ID缺失");
        }
        
        if (merchant.getName() == null || merchant.getName().trim().isEmpty()) {
            errors.add("商户名称缺失");
        }
        
        // 可选字段检查（警告级别）
        if (merchant.getLocation() == null || merchant.getLocation().trim().isEmpty()) {
            warnings.add("商户地址缺失");
        }
        
        if (merchant.getLat() == null || merchant.getLng() == null) {
            warnings.add("商户坐标缺失");
        } else {
            // 验证坐标范围（中国大致范围）
            if (merchant.getLat() < 18 || merchant.getLat() > 54 || 
                merchant.getLng() < 73 || merchant.getLng() > 135) {
                warnings.add("商户坐标超出合理范围");
            }
        }
        
        if (merchant.getPriceAvg() <= 0) {
            warnings.add("商户平均价格无效");
        }
        
        if (merchant.getCuisineTags() == null || merchant.getCuisineTags().isEmpty()) {
            warnings.add("商户菜系标签缺失");
        }
        
        if (merchant.getTasteVector() == null) {
            warnings.add("商户口味向量缺失");
        }
        
        return new ValidationResult(errors, warnings);
    }
    
    /**
     * 校验结果
     */
    public static class ValidationResult {
        private final List<String> errors;
        private final List<String> warnings;
        private final boolean valid;
        
        public ValidationResult(List<String> errors, List<String> warnings) {
            this.errors = errors;
            this.warnings = warnings;
            this.valid = errors.isEmpty();
        }
        
        public boolean isValid() {
            return valid;
        }
        
        public boolean hasWarnings() {
            return !warnings.isEmpty();
        }
        
        public List<String> getErrors() {
            return errors;
        }
        
        public List<String> getWarnings() {
            return warnings;
        }
    }
}

