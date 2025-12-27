package com.example.teamdining.domain.merchant.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * 商户实体。
 */
@Entity
@Table(name = "merchant", indexes = {
    @Index(name = "idx_location", columnList = "location"),
    @Index(name = "idx_crawl_status", columnList = "crawl_status")
})
public class MerchantEntity {
    
    @Id
    @Column(name = "id", length = 64)
    private String id;
    
    @Column(name = "name", length = 256, nullable = false)
    private String name;
    
    @Column(name = "cuisine_tags", columnDefinition = "TEXT")
    private String cuisineTagsJson; // JSON格式存储菜系标签列表
    
    /**
     * 商户口味向量（甜度、辣度、咸度）
     */
    @Column(name = "taste_vector_json", columnDefinition = "TEXT")
    private String tasteVectorJson; // JSON格式存储口味向量
    
    @Column(name = "price_avg", columnDefinition = "DECIMAL(10,2)")
    private Double priceAvg;
    
    @Column(name = "location", length = 256)
    private String location;
    
    @Column(name = "lat", columnDefinition = "DECIMAL(10,7)")
    private Double lat;
    
    @Column(name = "lng", columnDefinition = "DECIMAL(10,7)")
    private Double lng;
    
    @Column(name = "taste_rating", columnDefinition = "DECIMAL(3,2)")
    private Double tasteRating;
    
    @Column(name = "service_rating", columnDefinition = "DECIMAL(3,2)")
    private Double serviceRating;
    
    @Column(name = "open_hours", length = 128)
    private String openHours;
    
    @Column(name = "has_private_room")
    private Boolean hasPrivateRoom = false;
    
    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
    
    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    @Column(name = "last_crawled_at")
    private LocalDateTime lastCrawledAt;
    
    @Column(name = "crawl_status", length = 32)
    @Enumerated(EnumType.STRING)
    private CrawlStatus crawlStatus = CrawlStatus.PENDING;
    
    /**
     * 商户原始链接（美团、大众点评等）
     */
    @Column(name = "source_url", length = 512)
    private String sourceUrl;
    
    /**
     * 数据来源（meituan/dianping/custom）
     */
    @Column(name = "source_platform", length = 32)
    private String sourcePlatform;
    
    /**
     * 商户在源平台的ID
     */
    @Column(name = "source_merchant_id", length = 128)
    private String sourceMerchantId;
    
    /**
     * 商户图片URL
     */
    @Column(name = "image_url", length = 512)
    private String imageUrl;
    
    /**
     * 商户描述
     */
    @Column(name = "description", columnDefinition = "TEXT")
    private String description;
    
    public enum CrawlStatus {
        PENDING,    // 待爬取
        SUCCESS,    // 爬取成功
        FAILED      // 爬取失败
    }
    
    // Getters and Setters
    public String getId() {
        return id;
    }
    
    public void setId(String id) {
        this.id = id;
    }
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public String getCuisineTagsJson() {
        return cuisineTagsJson;
    }
    
    public void setCuisineTagsJson(String cuisineTagsJson) {
        this.cuisineTagsJson = cuisineTagsJson;
    }
    
    public String getTasteVectorJson() {
        return tasteVectorJson;
    }
    
    public void setTasteVectorJson(String tasteVectorJson) {
        this.tasteVectorJson = tasteVectorJson;
    }
    
    public Double getPriceAvg() {
        return priceAvg;
    }
    
    public void setPriceAvg(Double priceAvg) {
        this.priceAvg = priceAvg;
    }
    
    public String getLocation() {
        return location;
    }
    
    public void setLocation(String location) {
        this.location = location;
    }
    
    public Double getLat() {
        return lat;
    }
    
    public void setLat(Double lat) {
        this.lat = lat;
    }
    
    public Double getLng() {
        return lng;
    }
    
    public void setLng(Double lng) {
        this.lng = lng;
    }
    
    public Double getTasteRating() {
        return tasteRating;
    }
    
    public void setTasteRating(Double tasteRating) {
        this.tasteRating = tasteRating;
    }
    
    public Double getServiceRating() {
        return serviceRating;
    }
    
    public void setServiceRating(Double serviceRating) {
        this.serviceRating = serviceRating;
    }
    
    public String getOpenHours() {
        return openHours;
    }
    
    public void setOpenHours(String openHours) {
        this.openHours = openHours;
    }
    
    public Boolean getHasPrivateRoom() {
        return hasPrivateRoom;
    }
    
    public void setHasPrivateRoom(Boolean hasPrivateRoom) {
        this.hasPrivateRoom = hasPrivateRoom;
    }
    
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
    
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
    
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
    
    public LocalDateTime getLastCrawledAt() {
        return lastCrawledAt;
    }
    
    public void setLastCrawledAt(LocalDateTime lastCrawledAt) {
        this.lastCrawledAt = lastCrawledAt;
    }
    
    public CrawlStatus getCrawlStatus() {
        return crawlStatus;
    }
    
    public void setCrawlStatus(CrawlStatus crawlStatus) {
        this.crawlStatus = crawlStatus;
    }
    
    public String getSourceUrl() {
        return sourceUrl;
    }
    
    public void setSourceUrl(String sourceUrl) {
        this.sourceUrl = sourceUrl;
    }
    
    public String getSourcePlatform() {
        return sourcePlatform;
    }
    
    public void setSourcePlatform(String sourcePlatform) {
        this.sourcePlatform = sourcePlatform;
    }
    
    public String getSourceMerchantId() {
        return sourceMerchantId;
    }
    
    public void setSourceMerchantId(String sourceMerchantId) {
        this.sourceMerchantId = sourceMerchantId;
    }
    
    public String getImageUrl() {
        return imageUrl;
    }
    
    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }
    
    public String getDescription() {
        return description;
    }
    
    public void setDescription(String description) {
        this.description = description;
    }
}