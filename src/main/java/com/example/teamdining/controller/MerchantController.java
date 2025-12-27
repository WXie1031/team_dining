package com.example.teamdining.controller;

import com.example.teamdining.domain.scoring.model.ExternalScoreRequest;
import com.example.teamdining.domain.scoring.model.FilterRequest;
import com.example.teamdining.domain.common.model.LocationPoint;
import com.example.teamdining.domain.merchant.model.Merchant;
import com.example.teamdining.domain.scoring.model.ScoreRequest;
import com.example.teamdining.domain.scoring.model.ScoreResult;
import com.example.teamdining.domain.user.model.UserFeature;
import com.example.teamdining.service.MerchantDataSource;
import com.example.teamdining.service.MerchantService;
import com.example.teamdining.service.ScoringService;
import com.example.teamdining.service.UserFeatureDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;
import java.util.Arrays;

@RestController
@RequestMapping("/api/merchants")
public class MerchantController {

    private static final Logger logger = LoggerFactory.getLogger(MerchantController.class);

    private final MerchantDataSource merchantDataSource;
    private final UserFeatureDataSource userFeatureDataSource;
    private final ScoringService scoringService;
    private final MerchantService merchantService;

    public MerchantController(MerchantDataSource merchantDataSource,
                              UserFeatureDataSource userFeatureDataSource,
                              ScoringService scoringService,
                              MerchantService merchantService) {
        this.merchantDataSource = merchantDataSource;
        this.userFeatureDataSource = userFeatureDataSource;
        this.scoringService = scoringService;
        this.merchantService = merchantService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> listMerchants(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String cuisine
    ) {
        List<Merchant> allMerchants = merchantDataSource.listMerchants();
        
        // 城市过滤
        if (city != null && !city.trim().isEmpty()) {
            allMerchants = allMerchants.stream()
                    .filter(m -> m.getLocation() != null && m.getLocation().contains(city))
                    .collect(Collectors.toList());
        }
        
        // 菜系过滤
        if (cuisine != null && !cuisine.trim().isEmpty()) {
            final String cuisineLower = cuisine.toLowerCase();
            allMerchants = allMerchants.stream()
                    .filter(m -> m.getCuisineTags() != null && 
                            m.getCuisineTags().stream()
                                    .anyMatch(tag -> tag.toLowerCase().contains(cuisineLower)))
                    .collect(Collectors.toList());
        }
        
        // 分页处理
        int total = allMerchants.size();
        int pageNum = (page != null && page > 0) ? page : 1;
        int pageSize = (size != null && size > 0) ? size : 20;
        int fromIndex = (pageNum - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, total);
        
        List<Merchant> pagedMerchants = (fromIndex < total) 
                ? allMerchants.subList(fromIndex, toIndex)
                : Collections.emptyList();
        
        Map<String, Object> result = new HashMap<>();
        result.put("data", pagedMerchants);
        result.put("total", total);
        result.put("page", pageNum);
        result.put("size", pageSize);
        result.put("totalPages", (int) Math.ceil((double) total / pageSize));
        
        return ResponseEntity.ok(result);
    }

    @PostMapping("/score")
    public ResponseEntity<List<ScoreResult>> score(@RequestBody ScoreRequest request) {
        List<UserFeature> users = userFeatureDataSource.getFeaturesForTeam(request.getTeamId());
        if (users.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        List<Merchant> merchants = merchantDataSource.listMerchantsByIds(request.getMerchantIds());
        
        // 过滤掉不在营业时间的商户
        String timeSlot = request.getTimeSlot();
        List<Merchant> openMerchants = merchants.stream()
                .filter(m -> scoringService.isMerchantOpen(timeSlot, m))
                .collect(Collectors.toList());
        
        List<ScoreResult> results = openMerchants.stream()
                .map(m -> scoringService.scoreMerchant(users, m, timeSlot, request.getOriginLocation()))
                .sorted(Comparator.comparing(ScoreResult::getTotalScore).reversed())
                .collect(Collectors.toList());
        return ResponseEntity.ok(results);
    }

    /**
     * 外部数据/用户自定义数据打分接口。
     * 前端可以把从美团等渠道获取的商户列表，以及用户特征，直接传入进行综合排序。
     */
    @PostMapping("/score/external")
    public ResponseEntity<List<ScoreResult>> scoreExternal(@RequestBody ExternalScoreRequest request) {
        List<UserFeature> users = request.getUsers();
        List<Merchant> merchants = request.getMerchants();
        if (users == null || users.isEmpty() || merchants == null || merchants.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        
        // 过滤掉不在营业时间的商户
        String timeSlot = request.getTimeSlot();
        List<Merchant> openMerchants = merchants.stream()
                .filter(m -> scoringService.isMerchantOpen(timeSlot, m))
                .collect(Collectors.toList());
        
        List<ScoreResult> results = openMerchants.stream()
                .map(m -> scoringService.scoreMerchant(users, m, timeSlot, request.getOriginLocation()))
                .sorted(Comparator.comparing(ScoreResult::getTotalScore).reversed())
                .collect(Collectors.toList());
        return ResponseEntity.ok(results);
    }

    /**
     * 获取排序结果接口。
     * 根据团队ID获取用户特征，对商户进行评分并排序返回。
     */
    @GetMapping("/rank")
    public ResponseEntity<List<ScoreResult>> rank(
            @RequestParam String teamId,
            @RequestParam(required = false) List<String> merchantIds,
            @RequestParam(required = false) String timeSlot,
            @RequestParam(required = false) Double originLat,
            @RequestParam(required = false) Double originLng
    ) {
        List<UserFeature> users = userFeatureDataSource.getFeaturesForTeam(teamId);
        if (users.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        
        List<Merchant> merchants = merchantDataSource.listMerchantsByIds(merchantIds);
        final LocationPoint originLocation;
        if (originLat != null && originLng != null) {
            originLocation = new LocationPoint(originLat, originLng);
        } else {
            originLocation = null;
        }
        
        // 过滤掉不在营业时间的商户
        List<Merchant> openMerchants = merchants.stream()
                .filter(m -> scoringService.isMerchantOpen(timeSlot, m))
                .collect(Collectors.toList());
        
        List<ScoreResult> results = openMerchants.stream()
                .map(m -> scoringService.scoreMerchant(users, m, timeSlot, originLocation))
                .sorted(Comparator.comparing(ScoreResult::getTotalScore).reversed())
                .collect(Collectors.toList());
        
        return ResponseEntity.ok(results);
    }

    @PostMapping("/filter")
    public ResponseEntity<List<Merchant>> filter(@RequestBody FilterRequest request) {
        List<Merchant> merchants = merchantDataSource.listMerchants();
        List<Merchant> filtered = merchants.stream()
                .filter(m -> request.getMaxBudget() == null || m.getPriceAvg() <= request.getMaxBudget())
                .filter(m -> request.getAvoidMerchants() == null || !request.getAvoidMerchants().contains(m.getId()))
                .filter(m -> request.getAvoidCuisines() == null || m.getCuisineTags().stream().noneMatch(request.getAvoidCuisines()::contains))
                .filter(m -> request.getNeedPrivateRoom() == null || m.isHasPrivateRoom() == request.getNeedPrivateRoom())
                .filter(m -> withinDistance(m, request.getOriginLocation(), request.getMaxDistanceKm()))
                .filter(m -> withinBusinessHours(m, request.getTimeSlot()))
                .collect(Collectors.toList());
        return ResponseEntity.ok(filtered);
    }

    private boolean withinDistance(Merchant m, LocationPoint origin, Double maxDistanceKm) {
        if (maxDistanceKm == null) {
            return true;
        }
        if (m.getLat() == null || m.getLng() == null) {
            return true; // 无坐标则不在此过滤
        }
        if (origin == null || origin.getLat() == null || origin.getLng() == null) {
            return true; // 未提供起点则不过滤
        }
        double km = haversineKm(origin.getLat(), origin.getLng(), m.getLat(), m.getLng());
        return km <= maxDistanceKm;
    }

    private boolean withinBusinessHours(Merchant m, String timeSlot) {
        if (timeSlot == null || timeSlot.trim().isEmpty()) {
            return true;
        }
        if (m.getOpenHours() == null || m.getOpenHours().trim().isEmpty()) {
            return true;
        }
        // 利用评分里的营业时间得分判定覆盖/重叠情况
        double score = scoringService.scoreMerchant(java.util.Collections.emptyList(), m, timeSlot, null)
                .getFactorScores()
                .getOrDefault("businessHours", 1.0);
        return score > 0.0;
    }

    private double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }
    
    /**
     * 手动刷新商户数据。
     * 触发爬虫任务，异步更新商户数据。
     */
    @PostMapping("/refresh")
    public ResponseEntity<Map<String, Object>> refreshMerchants(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String cuisine
    ) {
        merchantService.refreshMerchants(city, cuisine);
        
        Map<String, Object> result = new HashMap<>();
        result.put("status", "started");
        result.put("message", "商户数据刷新任务已启动");
        result.put("city", city);
        result.put("cuisine", cuisine);
        
        return ResponseEntity.ok(result);
    }
    
    /**
     * 测试爬虫功能（同步，用于调试）。
     * 直接调用爬虫服务，返回结果，不保存到数据库。
     */
    @GetMapping("/test-crawler")
    public ResponseEntity<Map<String, Object>> testCrawler(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String cuisine,
            @RequestParam(defaultValue = "10") int limit
    ) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            // 直接调用爬虫服务（不通过MerchantService，避免异步）
            com.example.teamdining.domain.crawler.service.MerchantCrawlerService crawlerService = 
                merchantService.getCrawlerService();
            
            if (crawlerService == null) {
                result.put("success", false);
                result.put("error", "爬虫服务未注入");
                return ResponseEntity.status(500).body(result);
            }
            
            String testCity = city != null && !city.trim().isEmpty() ? city : "上海";
            logger.info("测试爬虫，city: {}, cuisine: {}, limit: {}", testCity, cuisine, limit);
            
            List<Merchant> merchants = crawlerService.crawlMerchants(testCity, cuisine, limit);
            
            result.put("success", true);
            result.put("city", testCity);
            result.put("cuisine", cuisine);
            result.put("limit", limit);
            result.put("merchantCount", merchants.size());
            result.put("merchants", merchants.stream()
                    .map(m -> {
                        Map<String, Object> merchantInfo = new HashMap<>();
                        merchantInfo.put("id", m.getId());
                        merchantInfo.put("name", m.getName());
                        merchantInfo.put("location", m.getLocation());
                        merchantInfo.put("priceAvg", m.getPriceAvg());
                        merchantInfo.put("cuisineTags", m.getCuisineTags());
                        return merchantInfo;
                    })
                    .collect(Collectors.toList()));
            
            logger.info("爬虫测试成功，获取到 {} 个商户", merchants.size());
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            logger.error("爬虫测试失败", e);
            result.put("success", false);
            result.put("error", e.getMessage());
            result.put("errorClass", e.getClass().getName());
            
            // 只返回错误信息的前几行，避免堆栈过长
            String[] stackTrace = Arrays.stream(e.getStackTrace())
                    .limit(5)
                    .map(StackTraceElement::toString)
                    .toArray(String[]::new);
            result.put("stackTrace", stackTrace);
            
            return ResponseEntity.status(500).body(result);
        }
    }
}

