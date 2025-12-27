package com.example.teamdining.service;

import com.example.teamdining.domain.user.model.UserFeature;

import java.util.List;

/**
 * 用户特征数据源插件接口。
 * 例如：从团队配置、用户画像服务、外部应用中获取。
 */
public interface UserFeatureDataSource {

    /**
     * 根据团队 ID 获取该团队成员的特征列表。
     */
    List<UserFeature> getFeaturesForTeam(String teamId);
}


