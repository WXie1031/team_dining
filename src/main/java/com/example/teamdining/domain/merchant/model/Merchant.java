package com.example.teamdining.domain.merchant.model;

import com.example.teamdining.domain.user.model.TasteVector;
import java.util.List;

public class Merchant {
    private String id;
    private String name;
    private List<String> cuisineTags;
    private double priceAvg;
    private String location;
    private Double lat;
    private Double lng;
    /**
     * 商户口味向量（甜度、辣度、咸度）
     */
    private TasteVector tasteVector;
    private double tasteRating;
    private double serviceRating;
    private boolean hasPrivateRoom;
    /**
     * 营业时间段，格式示例："10:00-22:00" 或多个时段逗号分隔 "10:00-14:00,17:00-22:30"
     * 简化处理：不区分周几，示例数据按每日相同营业时间。
     */
    private String openHours;
    
    /**
     * 商户原始链接
     */
    private String sourceUrl;
    
    /**
     * 数据来源平台
     */
    private String sourcePlatform;
    
    /**
     * 源平台商户ID
     */
    private String sourceMerchantId;
    
    /**
     * 商户图片URL
     */
    private String imageUrl;
    
    /**
     * 商户描述
     */
    private String description;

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

    public List<String> getCuisineTags() {
        return cuisineTags;
    }

    public void setCuisineTags(List<String> cuisineTags) {
        this.cuisineTags = cuisineTags;
    }

    public double getPriceAvg() {
        return priceAvg;
    }

    public void setPriceAvg(double priceAvg) {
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

    public double getTasteRating() {
        return tasteRating;
    }

    public void setTasteRating(double tasteRating) {
        this.tasteRating = tasteRating;
    }

    public double getServiceRating() {
        return serviceRating;
    }

    public void setServiceRating(double serviceRating) {
        this.serviceRating = serviceRating;
    }

    public boolean isHasPrivateRoom() {
        return hasPrivateRoom;
    }

    public void setHasPrivateRoom(boolean hasPrivateRoom) {
        this.hasPrivateRoom = hasPrivateRoom;
    }

    public String getOpenHours() {
        return openHours;
    }

    public void setOpenHours(String openHours) {
        this.openHours = openHours;
    }
    
    public TasteVector getTasteVector() {
        return tasteVector;
    }
    
    public void setTasteVector(TasteVector tasteVector) {
        this.tasteVector = tasteVector;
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