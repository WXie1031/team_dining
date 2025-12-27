package com.example.teamdining.service;

import com.example.teamdining.domain.common.model.LocationPoint;
import com.example.teamdining.domain.merchant.model.Merchant;
import com.example.teamdining.domain.scoring.model.ScoreResult;
import com.example.teamdining.domain.user.model.TasteVector;
import com.example.teamdining.domain.user.model.UserFeature;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ScoringService {
    private final Map<String, Double> weights;

    public ScoringService() {
        weights = new HashMap<>();
        weights.put("taste", 0.28);
        weights.put("distance", 0.22);
        weights.put("spend", 0.18);
        weights.put("tasteRating", 0.12);
        weights.put("serviceRating", 0.12);
        weights.put("boredom", -0.08);
        // 预留补充维度：营业时间匹配，默认 0.06（从“其他”中拆出）
        weights.put("businessHours", 0.06);
    }

    public ScoreResult scoreMerchant(List<UserFeature> users,
                                     Merchant merchant,
                                     String timeSlot,
                                     LocationPoint originLocation) {
        Map<String, Double> factor = new HashMap<>();
        double taste = avgTasteMatch(users, merchant);
        double distance = distanceScore(users, merchant, originLocation);
        double spend = avgSpendMatch(users, merchant);
        double boredom = boredomPenalty(users, merchant);
        double businessHours = businessHourScore(timeSlot, merchant);

        factor.put("taste", taste);
        factor.put("distance", distance);
        factor.put("spend", spend);
        factor.put("tasteRating", normalize(merchant.getTasteRating(), 5.0));
        factor.put("serviceRating", normalize(merchant.getServiceRating(), 5.0));
        factor.put("boredom", boredom);
        factor.put("businessHours", businessHours);

        double total = weights.get("taste") * taste
                + weights.get("distance") * distance
                + weights.get("spend") * spend
                + weights.get("tasteRating") * factor.get("tasteRating")
                + weights.get("serviceRating") * factor.get("serviceRating")
                + weights.get("boredom") * boredom
                + weights.get("businessHours") * businessHours;

        ScoreResult r = new ScoreResult();
        r.setMerchantId(merchant.getId());
        r.setFactorScores(factor);
        r.setTotalScore(total);
        r.setBoredomRisk(boredom < -0.3);
        r.setExplanation("Weighted sum based on taste/distance/spend/ratings/business hours with boredom penalty.");
        return r;
    }

    /**
     * 计算口味匹配度。
     * 使用余弦相似度计算用户口味向量与商户口味向量的匹配度。
     * 同时考虑菜系偏好。
     */
    private double avgTasteMatch(List<UserFeature> users, Merchant m) {
        if (users.isEmpty()) {
            return 0;
        }
        
        double sum = 0;
        for (UserFeature u : users) {
            double tasteScore = 0.0;
            
            // 1. 使用余弦相似度计算口味向量匹配度（权重70%）
            if (u.getTasteVector() != null && m.getTasteVector() != null) {
                double cosineSim = u.getTasteVector().cosineSimilarity(m.getTasteVector());
                tasteScore += cosineSim * 0.7;
            } else {
                // 如果没有口味向量，使用旧逻辑作为fallback
                if (u.getTasteProfile() != null && m.getTasteVector() != null) {
                    // 简单映射
                    com.example.teamdining.domain.user.model.TasteVector userVector = new com.example.teamdining.domain.user.model.TasteVector();
                    if ("spicy".equalsIgnoreCase(u.getTasteProfile())) {
                        userVector.setSpiciness(0.8);
                    } else if ("sweet".equalsIgnoreCase(u.getTasteProfile())) {
                        userVector.setSweetness(0.8);
                    } else if ("salty".equalsIgnoreCase(u.getTasteProfile())) {
                        userVector.setSaltiness(0.8);
                    }
                    double cosineSim = userVector.cosineSimilarity(m.getTasteVector());
                    tasteScore += cosineSim * 0.7;
                }
            }
            
            // 2. 菜系偏好匹配度（权重30%）
            if (u.getCuisinePrefs() != null && !u.getCuisinePrefs().isEmpty()
                    && m.getCuisineTags() != null && !m.getCuisineTags().isEmpty()) {
                long overlap = u.getCuisinePrefs().stream()
                        .filter(tag -> m.getCuisineTags().contains(tag))
                        .count();
                double cuisineScore = (double) overlap / Math.max(m.getCuisineTags().size(), 1);
                tasteScore += cuisineScore * 0.3;
            } else {
                // 如果没有菜系偏好，给中性分
                tasteScore += 0.5 * 0.3;
            }
            
            sum += Math.min(tasteScore, 1.0);
        }
        
        return sum / users.size();
    }

    private double distanceScore(List<UserFeature> users, Merchant merchant, LocationPoint origin) {
        List<Double> distances = new ArrayList<>();
        
        // 优先级1: 使用请求中的 originLocation
        if (origin != null && origin.getLat() != null && origin.getLng() != null
                && merchant.getLat() != null && merchant.getLng() != null) {
            distances.add(haversineKm(origin.getLat(), origin.getLng(), merchant.getLat(), merchant.getLng()));
        }
        
        // 优先级2: 使用用户的当前地理位置（入队时获取）
        for (UserFeature u : users) {
            if (u.getCurrentLat() != null && u.getCurrentLng() != null
                    && merchant.getLat() != null && merchant.getLng() != null) {
                distances.add(haversineKm(u.getCurrentLat(), u.getCurrentLng(), merchant.getLat(), merchant.getLng()));
            }
        }
        
        // 优先级3: 使用用户的常驻位置（homeLat/homeLng）
        if (distances.isEmpty()) {
            for (UserFeature u : users) {
                if (u.getHomeLat() != null && u.getHomeLng() != null
                        && merchant.getLat() != null && merchant.getLng() != null) {
                    distances.add(haversineKm(u.getHomeLat(), u.getHomeLng(), merchant.getLat(), merchant.getLng()));
                }
            }
        }
        
        if (distances.isEmpty()) {
            // 无地理信息时给中性分
            return 0.5;
        }
        
        // 取平均距离
        double avgKm = distances.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        return mapDistanceToScore(avgKm);
    }

    private double avgSpendMatch(List<UserFeature> users, Merchant m) {
        if (users.isEmpty()) {
            return 0;
        }
        double sum = 0;
        for (UserFeature u : users) {
            double diff = Math.abs(u.getAvgSpend() - m.getPriceAvg());
            double score = 1 - Math.min(diff / 200.0, 1.0); // simple decay
            sum += score;
        }
        return sum / users.size();
    }

    private double boredomPenalty(List<UserFeature> users, Merchant m) {
        double penalty = 0;
        for (UserFeature u : users) {
            if (u.getRecentVisits() == null) {
                continue;
            }
            long recent = u.getRecentVisits().stream()
                    .filter(v -> m.getId().equals(v.getMerchantId()))
                    .filter(v -> Duration.between(v.getVisitedAt(), Instant.now()).toDays() <= 30)
                    .count();
            penalty -= recent >= 2 ? 0.5 : (recent == 1 ? 0.2 : 0);
        }
        return penalty;
    }

    /**
     * 检查商户是否在营业时间。
     * 
     * @param timeSlot 时间段（如果为null，使用当前时间）
     * @param merchant 商户
     * @return true表示在营业时间，false表示不在营业时间
     */
    public boolean isMerchantOpen(String timeSlot, Merchant merchant) {
        if (merchant.getOpenHours() == null || merchant.getOpenHours().trim().isEmpty()) {
            // 没有营业时间信息，默认认为营业
            return true;
        }
        
        // 如果没有提供timeSlot，使用当前时间
        String actualTimeSlot = timeSlot;
        if (actualTimeSlot == null || actualTimeSlot.trim().isEmpty()) {
            LocalDateTime now = LocalDateTime.now();
            LocalTime currentTime = now.toLocalTime();
            // 生成当前时间的时间段（假设用餐时长为2小时）
            LocalTime endTime = currentTime.plusHours(2);
            actualTimeSlot = String.format("%s/%s", 
                currentTime.format(DateTimeFormatter.ofPattern("HH:mm")),
                endTime.format(DateTimeFormatter.ofPattern("HH:mm")));
        }
        
        TimeRange desired = parseTimeSlot(actualTimeSlot);
        if (desired == null) {
            // 解析失败，默认认为营业
            return true;
        }
        
        List<TimeRange> ranges = parseOpenHours(merchant.getOpenHours());
        if (ranges.isEmpty()) {
            // 无法解析营业时间，默认认为营业
            return true;
        }
        
        // 检查是否有任何营业时间段覆盖或重叠期望时间段
        for (TimeRange r : ranges) {
            if (covers(r, desired) || overlaps(r, desired)) {
                return true;
            }
        }
        
        return false;
    }
    
    private double businessHourScore(String timeSlot, Merchant merchant) {
        // 如果不在营业时间，返回0分（会被过滤掉）
        if (!isMerchantOpen(timeSlot, merchant)) {
            return 0.0;
        }
        
        if (timeSlot == null || timeSlot.trim().isEmpty()) {
            return 1.0; // 未提供时间段，不做惩罚
        }
        if (merchant.getOpenHours() == null || merchant.getOpenHours().trim().isEmpty()) {
            return 0.7; // 信息缺失，给中性略低分
        }
        TimeRange desired = parseTimeSlot(timeSlot);
        if (desired == null) {
            return 0.7;
        }
        List<TimeRange> ranges = parseOpenHours(merchant.getOpenHours());
        if (ranges.isEmpty()) {
            return 0.7;
        }
        for (TimeRange r : ranges) {
            if (covers(r, desired)) {
                return 1.0;
            }
            if (overlaps(r, desired)) {
                return 0.6;
            }
        }
        return 0.0;
    }

    private boolean covers(TimeRange open, TimeRange desired) {
        return !open.start.isAfter(desired.start) && !open.end.isBefore(desired.end);
    }

    private boolean overlaps(TimeRange a, TimeRange b) {
        return !a.end.isBefore(b.start) && !b.end.isBefore(a.start);
    }

    private TimeRange parseTimeSlot(String timeSlot) {
        try {
            // 允许 "2025-12-24T19:00/2025-12-24T21:00" 或 "19:00/21:00"
            String[] parts = timeSlot.split("/");
            if (parts.length != 2) {
                return null;
            }
            if (parts[0].contains("T")) {
                LocalDateTime s = LocalDateTime.parse(parts[0]);
                LocalDateTime e = LocalDateTime.parse(parts[1]);
                return new TimeRange(s.toLocalTime(), e.toLocalTime());
            } else {
                LocalTime s = LocalTime.parse(parts[0]);
                LocalTime e = LocalTime.parse(parts[1]);
                return new TimeRange(s, e);
            }
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    private List<TimeRange> parseOpenHours(String openHours) {
        List<TimeRange> list = new ArrayList<>();
        String[] segments = openHours.split(",");
        for (String seg : segments) {
            String trimmed = seg.trim();
            if (trimmed.isEmpty()) continue;
            String[] parts = trimmed.split("-");
            if (parts.length != 2) continue;
            try {
                LocalTime s = LocalTime.parse(parts[0].trim());
                LocalTime e = LocalTime.parse(parts[1].trim());
                list.add(new TimeRange(s, e));
            } catch (DateTimeParseException ignored) {
            }
        }
        return list;
    }

    private double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double R = 6371.0; // 地球半径 km
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    private double mapDistanceToScore(double km) {
        if (km <= 1) return 1.0;
        if (km <= 3) return 0.85;
        if (km <= 5) return 0.7;
        if (km <= 10) return 0.4;
        return 0.1;
    }

    private static class TimeRange {
        final LocalTime start;
        final LocalTime end;

        TimeRange(LocalTime start, LocalTime end) {
            this.start = start;
            this.end = end;
        }
    }

    private double normalize(double value, double max) {
        if (max <= 0) {
            return 0;
        }
        double v = value / max;
        return Math.max(0, Math.min(1, v));
    }
}

