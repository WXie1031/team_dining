package com.example.teamdining.domain.user.model;

/**
 * 口味向量。
 * 表示用户对甜度、辣度、咸度的偏好程度。
 * 每个维度范围：0.0 - 1.0
 * - 0.0: 完全不接受
 * - 0.5: 中等偏好
 * - 1.0: 非常喜欢
 */
public class TasteVector {
    
    /**
     * 甜度偏好 (0.0 - 1.0)
     */
    private double sweetness;
    
    /**
     * 辣度偏好 (0.0 - 1.0)
     */
    private double spiciness;
    
    /**
     * 咸度偏好 (0.0 - 1.0)
     */
    private double saltiness;
    
    public TasteVector() {
        this(0.5, 0.5, 0.5); // 默认中等偏好
    }
    
    public TasteVector(double sweetness, double spiciness, double saltiness) {
        this.sweetness = clamp(sweetness);
        this.spiciness = clamp(spiciness);
        this.saltiness = clamp(saltiness);
    }
    
    /**
     * 将值限制在0.0-1.0范围内。
     */
    private double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
    
    /**
     * 计算与另一个口味向量的余弦相似度。
     * 返回值范围：0.0 - 1.0，值越大表示口味越相似。
     */
    public double cosineSimilarity(TasteVector other) {
        if (other == null) {
            return 0.0;
        }
        
        double dotProduct = this.sweetness * other.sweetness
                + this.spiciness * other.spiciness
                + this.saltiness * other.saltiness;
        
        double magnitudeThis = Math.sqrt(
                this.sweetness * this.sweetness
                + this.spiciness * this.spiciness
                + this.saltiness * this.saltiness
        );
        
        double magnitudeOther = Math.sqrt(
                other.sweetness * other.sweetness
                + other.spiciness * other.spiciness
                + other.saltiness * other.saltiness
        );
        
        if (magnitudeThis == 0.0 || magnitudeOther == 0.0) {
            return 0.0;
        }
        
        return dotProduct / (magnitudeThis * magnitudeOther);
    }
    
    /**
     * 计算欧氏距离。
     * 返回值范围：0.0 - sqrt(3)，值越小表示口味越相似。
     */
    public double euclideanDistance(TasteVector other) {
        if (other == null) {
            return Math.sqrt(3.0); // 最大距离
        }
        
        double diffSweet = this.sweetness - other.sweetness;
        double diffSpicy = this.spiciness - other.spiciness;
        double diffSalt = this.saltiness - other.saltiness;
        
        return Math.sqrt(diffSweet * diffSweet + diffSpicy * diffSpicy + diffSalt * diffSalt);
    }
    
    public double getSweetness() {
        return sweetness;
    }
    
    public void setSweetness(double sweetness) {
        this.sweetness = clamp(sweetness);
    }
    
    public double getSpiciness() {
        return spiciness;
    }
    
    public void setSpiciness(double spiciness) {
        this.spiciness = clamp(spiciness);
    }
    
    public double getSaltiness() {
        return saltiness;
    }
    
    public void setSaltiness(double saltiness) {
        this.saltiness = clamp(saltiness);
    }
    
    @Override
    public String toString() {
        return String.format("TasteVector(sweet=%.2f, spicy=%.2f, salt=%.2f)", 
                sweetness, spiciness, saltiness);
    }
}