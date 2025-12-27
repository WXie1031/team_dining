package com.example.teamdining.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * 地理编码服务。
 * 将地址字符串转换为经纬度坐标。
 * 支持多个服务提供商：高德地图、百度地图、腾讯地图。
 */
@Service
public class GeocodingService {
    
    private static final Logger logger = LoggerFactory.getLogger(GeocodingService.class);
    
    private final ObjectMapper objectMapper;
    private HttpClient httpClient; // 改为非 final，在 @PostConstruct 中初始化
    
    @Value("${app.geocoding.provider:amap}")
    private String provider; // 可选值：amap（高德）、baidu（百度）、tencent（腾讯）
    
    @Value("${app.geocoding.amap.key:}")
    private String amapKey;
    
    @Value("${app.geocoding.baidu.key:}")
    private String baiduKey;
    
    @Value("${app.geocoding.tencent.key:}")
    private String tencentKey;
    
    @Value("${app.geocoding.timeout:5000}")
    private int timeout;
    
    // 缓存已查询的地址，避免重复请求
    private final Map<String, LocationResult> addressCache = new HashMap<>();
    
    public GeocodingService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        // HttpClient 在 @PostConstruct 中初始化，因为 timeout 在构造函数执行时还未注入
    }
    
    /**
     * 在属性注入后初始化 HttpClient，使用正确的 timeout 配置
     */
    @jakarta.annotation.PostConstruct
    private void initHttpClient() {
        // 确保 timeout 至少为 1 秒，避免无效的 Duration (PT0S)
        int actualTimeout = Math.max(timeout, 1000);
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(actualTimeout))
                .build();
    }
    
    /**
     * 将地址转换为经纬度。
     * 
     * @param address 地址字符串
     * @return 经纬度结果，如果转换失败返回null
     */
    public LocationResult geocode(String address) {
        if (address == null || address.trim().isEmpty()) {
            return null;
        }
        
        // 检查缓存
        String cacheKey = address.trim();
        if (addressCache.containsKey(cacheKey)) {
            logger.debug("从缓存获取地址坐标，address: {}", address);
            return addressCache.get(cacheKey);
        }
        
        LocationResult result = null;
        
        try {
            switch (provider.toLowerCase()) {
                case "amap":
                    result = geocodeByAmap(address);
                    break;
                case "baidu":
                    result = geocodeByBaidu(address);
                    break;
                case "tencent":
                    result = geocodeByTencent(address);
                    break;
                default:
                    logger.warn("未知的地理编码服务提供商: {}，使用高德地图", provider);
                    result = geocodeByAmap(address);
            }
            
            // 如果主服务失败，尝试备用服务
            if (result == null || !result.isSuccess()) {
                logger.warn("主服务 {} 失败，尝试备用服务", provider);
                if (!"amap".equals(provider)) {
                    result = geocodeByAmap(address);
                } else if (!"baidu".equals(provider)) {
                    result = geocodeByBaidu(address);
                }
            }
            
            // 缓存结果（包括失败的结果，避免重复请求）
            if (result != null) {
                addressCache.put(cacheKey, result);
            }
            
        } catch (Exception e) {
            logger.error("地理编码失败，address: {}", address, e);
        }
        
        return result;
    }
    
    /**
     * 使用高德地图API进行地理编码。
     */
    private LocationResult geocodeByAmap(String address) {
        if (amapKey == null || amapKey.isEmpty()) {
            logger.warn("高德地图API Key未配置");
            return null;
        }
        
        try {
            String encodedAddress = URLEncoder.encode(address, StandardCharsets.UTF_8);
            String url = String.format(
                "https://restapi.amap.com/v3/geocode/geo?key=%s&address=%s",
                amapKey, encodedAddress
            );
            
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofMillis(timeout))
                    .GET()
                    .build();
            
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            
            if (response.statusCode() == 200) {
                JsonNode json = objectMapper.readTree(response.body());
                String status = json.path("status").asText();
                
                if ("1".equals(status)) {
                    JsonNode geocodes = json.path("geocodes");
                    if (geocodes.isArray() && geocodes.size() > 0) {
                        JsonNode first = geocodes.get(0);
                        String location = first.path("location").asText();
                        if (location != null && !location.isEmpty()) {
                            String[] coords = location.split(",");
                            if (coords.length == 2) {
                                double lng = Double.parseDouble(coords[0]);
                                double lat = Double.parseDouble(coords[1]);
                                logger.debug("高德地图地理编码成功，address: {}, lat: {}, lng: {}", address, lat, lng);
                                return new LocationResult(lat, lng, "amap");
                            }
                        }
                    }
                } else {
                    logger.warn("高德地图地理编码失败，status: {}, info: {}", status, json.path("info").asText());
                }
            }
            
        } catch (Exception e) {
            logger.error("高德地图地理编码异常，address: {}", address, e);
        }
        
        return null;
    }
    
    /**
     * 使用百度地图API进行地理编码。
     */
    private LocationResult geocodeByBaidu(String address) {
        if (baiduKey == null || baiduKey.isEmpty()) {
            logger.warn("百度地图API Key未配置");
            return null;
        }
        
        try {
            String encodedAddress = URLEncoder.encode(address, StandardCharsets.UTF_8);
            String url = String.format(
                "https://api.map.baidu.com/geocoding/v3/?address=%s&output=json&ak=%s",
                encodedAddress, baiduKey
            );
            
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofMillis(timeout))
                    .GET()
                    .build();
            
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            
            if (response.statusCode() == 200) {
                JsonNode json = objectMapper.readTree(response.body());
                int status = json.path("status").asInt();
                
                if (status == 0) {
                    JsonNode result = json.path("result");
                    JsonNode location = result.path("location");
                    double lng = location.path("lng").asDouble();
                    double lat = location.path("lat").asDouble();
                    logger.debug("百度地图地理编码成功，address: {}, lat: {}, lng: {}", address, lat, lng);
                    return new LocationResult(lat, lng, "baidu");
                } else {
                    logger.warn("百度地图地理编码失败，status: {}", status);
                }
            }
            
        } catch (Exception e) {
            logger.error("百度地图地理编码异常，address: {}", address, e);
        }
        
        return null;
    }
    
    /**
     * 使用腾讯地图API进行地理编码。
     */
    private LocationResult geocodeByTencent(String address) {
        if (tencentKey == null || tencentKey.isEmpty()) {
            logger.warn("腾讯地图API Key未配置");
            return null;
        }
        
        try {
            String encodedAddress = URLEncoder.encode(address, StandardCharsets.UTF_8);
            String url = String.format(
                "https://apis.map.qq.com/ws/geocoder/v1/?address=%s&key=%s",
                encodedAddress, tencentKey
            );
            
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofMillis(timeout))
                    .GET()
                    .build();
            
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            
            if (response.statusCode() == 200) {
                JsonNode json = objectMapper.readTree(response.body());
                int status = json.path("status").asInt();
                
                if (status == 0) {
                    JsonNode result = json.path("result");
                    JsonNode location = result.path("location");
                    double lat = location.path("lat").asDouble();
                    double lng = location.path("lng").asDouble();
                    logger.debug("腾讯地图地理编码成功，address: {}, lat: {}, lng: {}", address, lat, lng);
                    return new LocationResult(lat, lng, "tencent");
                } else {
                    logger.warn("腾讯地图地理编码失败，status: {}", status);
                }
            }
            
        } catch (Exception e) {
            logger.error("腾讯地图地理编码异常，address: {}", address, e);
        }
        
        return null;
    }
    
    /**
     * 地理编码结果。
     */
    public static class LocationResult {
        private final double lat;
        private final double lng;
        private final String provider;
        private final boolean success;
        
        public LocationResult(double lat, double lng, String provider) {
            this.lat = lat;
            this.lng = lng;
            this.provider = provider;
            this.success = true;
        }
        
        private LocationResult() {
            this.lat = 0;
            this.lng = 0;
            this.provider = null;
            this.success = false;
        }
        
        public static LocationResult failure() {
            return new LocationResult();
        }
        
        public double getLat() {
            return lat;
        }
        
        public double getLng() {
            return lng;
        }
        
        public String getProvider() {
            return provider;
        }
        
        public boolean isSuccess() {
            return success;
        }
    }
}

