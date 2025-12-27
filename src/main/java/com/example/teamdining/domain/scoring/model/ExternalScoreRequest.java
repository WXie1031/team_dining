package com.example.teamdining.domain.scoring.model;

import com.example.teamdining.domain.common.model.LocationPoint;
import com.example.teamdining.domain.user.model.UserFeature;
import com.example.teamdining.domain.merchant.model.Merchant;
import java.util.List;

/**
 * 用于外部应用或用户手动输入的商户/用户数据打分请求。
 * 例如：前端先从美团获取一批商户列表，再连同用户画像一起传入。
 */
public class ExternalScoreRequest {

    /**
     * 参与本次决策的用户特征列表（可以是团队成员，也可以是单个用户）。
     */
    private List<UserFeature> users;

    /**
     * 待候选的商户列表（从美团、点评、自有系统等获取）。
     */
    private List<Merchant> merchants;
    /**
     * 用餐时间段，格式示例：2025-12-24T19:00/2025-12-24T21:00
     */
    private String timeSlot;
    /**
     * 上车点/集合点坐标，优先用于距离计算。
     */
    private LocationPoint originLocation;

    public List<UserFeature> getUsers() {
        return users;
    }

    public void setUsers(List<UserFeature> users) {
        this.users = users;
    }

    public List<Merchant> getMerchants() {
        return merchants;
    }

    public void setMerchants(List<Merchant> merchants) {
        this.merchants = merchants;
    }

    public String getTimeSlot() {
        return timeSlot;
    }

    public void setTimeSlot(String timeSlot) {
        this.timeSlot = timeSlot;
    }

    public LocationPoint getOriginLocation() {
        return originLocation;
    }

    public void setOriginLocation(LocationPoint originLocation) {
        this.originLocation = originLocation;
    }
}