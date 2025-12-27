-- ============================================
-- 团餐推荐系统 - 数据库建表语句
-- 数据库：MySQL 8.0+
-- 字符集：utf8mb4
-- ============================================

-- 创建数据库（如果不存在）
CREATE DATABASE IF NOT EXISTS teamdining 
    CHARACTER SET utf8mb4 
    COLLATE utf8mb4_unicode_ci;

USE teamdining;

-- ============================================
-- 1. 用户特征表 (user_feature)
-- ============================================
CREATE TABLE IF NOT EXISTS user_feature (
    user_id VARCHAR(64) NOT NULL COMMENT '用户ID',
    cuisine_prefs TEXT COMMENT '菜系偏好（JSON数组格式）',
    taste_vector_json TEXT COMMENT '口味向量（JSON格式：甜度、辣度、咸度）',
    taste_profile VARCHAR(32) COMMENT '口味特征（已废弃，保留兼容）',
    avg_spend DECIMAL(10, 2) COMMENT '平均消费',
    location VARCHAR(128) COMMENT '位置信息',
    current_lat DECIMAL(10, 7) COMMENT '当前纬度（入队时获取）',
    current_lng DECIMAL(10, 7) COMMENT '当前经度（入队时获取）',
    home_lat DECIMAL(10, 7) COMMENT '常驻纬度',
    home_lng DECIMAL(10, 7) COMMENT '常驻经度',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    last_crawled_at TIMESTAMP NULL COMMENT '最后爬取时间',
    PRIMARY KEY (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户特征表';

-- ============================================
-- 2. 用户访问记录表 (user_visit_record)
-- ============================================
CREATE TABLE IF NOT EXISTS user_visit_record (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    user_id VARCHAR(64) NOT NULL COMMENT '用户ID',
    merchant_id VARCHAR(64) NOT NULL COMMENT '商户ID',
    visit_time TIMESTAMP NOT NULL COMMENT '访问时间',
    spend DECIMAL(10, 2) COMMENT '消费金额',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    INDEX idx_user_visit (user_id, visit_time) COMMENT '用户访问索引（用于查询用户历史记录）',
    INDEX idx_merchant_visit (merchant_id, visit_time) COMMENT '商户访问索引（用于统计商户访问次数）',
    INDEX idx_user_id (user_id) COMMENT '用户ID索引'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户访问记录表（用于计算吃腻惩罚）';

-- ============================================
-- 3. 商户表 (merchant)
-- ============================================
CREATE TABLE IF NOT EXISTS merchant (
    id VARCHAR(64) NOT NULL COMMENT '商户ID',
    name VARCHAR(256) NOT NULL COMMENT '商户名称',
    cuisine_tags TEXT COMMENT '菜系标签（JSON数组格式）',
    taste_vector_json TEXT COMMENT '商户口味向量（JSON格式：甜度、辣度、咸度）',
    price_avg DECIMAL(10, 2) COMMENT '平均价格',
    location VARCHAR(256) COMMENT '位置信息',
    lat DECIMAL(10, 7) COMMENT '纬度',
    lng DECIMAL(10, 7) COMMENT '经度',
    taste_rating DECIMAL(3, 2) COMMENT '口味评分（0-5分）',
    service_rating DECIMAL(3, 2) COMMENT '服务评分（0-5分）',
    open_hours VARCHAR(128) COMMENT '营业时间',
    has_private_room BOOLEAN DEFAULT FALSE COMMENT '是否有包间',
    source_url VARCHAR(512) COMMENT '商户原始链接（美团、大众点评等）',
    source_platform VARCHAR(32) COMMENT '数据来源平台（meituan/dianping/custom）',
    source_merchant_id VARCHAR(128) COMMENT '商户在源平台的ID',
    image_url VARCHAR(512) COMMENT '商户图片URL',
    description TEXT COMMENT '商户描述',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    last_crawled_at TIMESTAMP NULL COMMENT '最后爬取时间',
    crawl_status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT '爬取状态（PENDING/SUCCESS/FAILED）',
    PRIMARY KEY (id),
    INDEX idx_location (location) COMMENT '位置索引',
    INDEX idx_crawl_status (crawl_status) COMMENT '爬取状态索引（用于查询需要更新的商户）',
    INDEX idx_source_platform (source_platform) COMMENT '来源平台索引',
    INDEX idx_coordinates (lat, lng) COMMENT '坐标索引（用于地理位置查询）'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商户表';

-- ============================================
-- 4. 团队表 (team)
-- ============================================
CREATE TABLE IF NOT EXISTS team (
    id VARCHAR(64) NOT NULL COMMENT '团队ID',
    name VARCHAR(128) NOT NULL COMMENT '团队名称',
    creator_id VARCHAR(64) NOT NULL COMMENT '创建者ID',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    INDEX idx_creator (creator_id) COMMENT '创建者索引'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='团队表';

-- ============================================
-- 5. 团队成员表 (team_member)
-- ============================================
CREATE TABLE IF NOT EXISTS team_member (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    team_id VARCHAR(64) NOT NULL COMMENT '团队ID',
    user_id VARCHAR(64) NOT NULL COMMENT '用户ID',
    joined_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_team_user (team_id, user_id) COMMENT '团队-用户唯一约束（防止重复加入）',
    INDEX idx_team_member (team_id, user_id) COMMENT '团队成员索引',
    INDEX idx_user_teams (user_id) COMMENT '用户团队索引（用于查询用户所属的所有团队）'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='团队成员表';

-- ============================================
-- 外键约束（可选，根据实际需求决定是否启用）
-- 注意：启用外键约束会影响性能，建议在开发环境启用，生产环境根据实际情况决定
-- ============================================

-- 用户访问记录表外键（可选）
-- ALTER TABLE user_visit_record 
--     ADD CONSTRAINT fk_visit_user 
--     FOREIGN KEY (user_id) REFERENCES user_feature(user_id) 
--     ON DELETE CASCADE ON UPDATE CASCADE;

-- 团队成员表外键（可选）
-- ALTER TABLE team_member 
--     ADD CONSTRAINT fk_member_team 
--     FOREIGN KEY (team_id) REFERENCES team(id) 
--     ON DELETE CASCADE ON UPDATE CASCADE;

-- ============================================
-- 初始化数据（可选）
-- ============================================

-- 示例：插入测试团队
-- INSERT INTO team (id, name, creator_id) 
-- VALUES ('test-team-1', '测试团队', 'user1');

-- ============================================
-- 视图（可选，用于常用查询）
-- ============================================

-- 团队成员特征视图（聚合团队所有成员的特征）
CREATE OR REPLACE VIEW v_team_features AS
SELECT 
    tm.team_id,
    tm.user_id,
    uf.cuisine_prefs,
    uf.taste_vector_json,
    uf.avg_spend,
    uf.current_lat,
    uf.current_lng,
    uf.home_lat,
    uf.home_lng,
    uf.location
FROM team_member tm
LEFT JOIN user_feature uf ON tm.user_id = uf.user_id;

-- 商户统计视图（统计商户访问次数等）
CREATE OR REPLACE VIEW v_merchant_stats AS
SELECT 
    m.id,
    m.name,
    m.location,
    COUNT(uvr.id) AS visit_count,
    AVG(uvr.spend) AS avg_visit_spend,
    MAX(uvr.visit_time) AS last_visit_time
FROM merchant m
LEFT JOIN user_visit_record uvr ON m.id = uvr.merchant_id
GROUP BY m.id, m.name, m.location;

-- ============================================
-- 存储过程（可选，用于复杂业务逻辑）
-- ============================================

-- 获取团队所有成员的特征（存储过程示例）
DELIMITER //
CREATE PROCEDURE IF NOT EXISTS sp_get_team_features(IN p_team_id VARCHAR(64))
BEGIN
    SELECT 
        uf.user_id,
        uf.cuisine_prefs,
        uf.taste_vector_json,
        uf.avg_spend,
        uf.current_lat,
        uf.current_lng,
        uf.home_lat,
        uf.home_lng
    FROM team_member tm
    INNER JOIN user_feature uf ON tm.user_id = uf.user_id
    WHERE tm.team_id = p_team_id;
END //
DELIMITER ;

-- ============================================
-- 索引优化建议
-- ============================================

-- 如果经常按时间范围查询访问记录，可以添加以下索引：
-- CREATE INDEX idx_visit_time_range ON user_visit_record(visit_time);

-- 如果经常按坐标范围查询商户，可以添加空间索引（MySQL 5.7+）：
-- ALTER TABLE merchant ADD SPATIAL INDEX idx_geo (POINT(lng, lat));

-- ============================================
-- 表注释说明
-- ============================================

-- user_feature: 存储用户的特征信息，包括口味偏好、消费水平、位置等
-- user_visit_record: 存储用户的商户访问记录，用于计算"吃腻惩罚"
-- merchant: 存储商户信息，支持从美团等平台爬取
-- team: 存储团队信息
-- team_member: 存储团队成员关系，支持多对多关系

-- ============================================
-- 数据维护建议
-- ============================================

-- 1. 定期清理过期的访问记录（如保留最近1年的记录）
-- DELETE FROM user_visit_record 
-- WHERE visit_time < DATE_SUB(NOW(), INTERVAL 1 YEAR);

-- 2. 定期更新需要爬取的商户状态
-- UPDATE merchant 
-- SET crawl_status = 'PENDING' 
-- WHERE last_crawled_at IS NULL 
--    OR last_crawled_at < DATE_SUB(NOW(), INTERVAL 7 DAY);

-- 3. 定期清理无效的商户数据
-- DELETE FROM merchant 
-- WHERE crawl_status = 'FAILED' 
--   AND last_crawled_at < DATE_SUB(NOW(), INTERVAL 30 DAY);

