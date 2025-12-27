-- 团队状态管理迁移脚本
-- 执行此脚本以添加团队状态字段和申请表

-- 1. 给team表添加status字段（如果不存在）
-- 注意：如果字段已存在，会报错但可以忽略，不影响后续操作
-- 如果看到 "Duplicate column name 'status'" 错误，说明字段已存在，可以忽略

-- 方法1：直接添加（如果已存在会报错，但可以忽略）
ALTER TABLE team 
ADD COLUMN IF NOT EXISTS status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE' COMMENT '团队状态：ACTIVE（活跃）、DISSOLVED（已解散）';

-- 如果上面的语句不支持 IF NOT EXISTS（MySQL 5.7 及以下），使用下面的动态SQL：
-- SET @dbname = DATABASE();
-- SET @tablename = 'team';
-- SET @columnname = 'status';
-- SET @preparedStatement = (SELECT IF(
--   (
--     SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
--     WHERE
--       (TABLE_SCHEMA = @dbname)
--       AND (TABLE_NAME = @tablename)
--       AND (COLUMN_NAME = @columnname)
--   ) > 0,
--   'SELECT ''status字段已存在，跳过添加'' AS message',
--   CONCAT('ALTER TABLE ', @tablename, ' ADD COLUMN ', @columnname, ' VARCHAR(32) NOT NULL DEFAULT ''ACTIVE'' COMMENT ''团队状态：ACTIVE（活跃）、DISSOLVED（已解散）''')
-- ));
-- PREPARE alterIfNotExists FROM @preparedStatement;
-- EXECUTE alterIfNotExists;
-- DEALLOCATE PREPARE alterIfNotExists;

-- 2. 创建团队申请表
CREATE TABLE IF NOT EXISTS team_application (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    team_id VARCHAR(64) NOT NULL COMMENT '团队ID',
    user_id VARCHAR(64) NOT NULL COMMENT '申请者ID',
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT '申请状态：PENDING（待审批）、APPROVED（已通过）、REJECTED（已拒绝）',
    reviewer_id VARCHAR(64) COMMENT '审批者ID（创建者）',
    reviewed_at TIMESTAMP NULL COMMENT '审批时间',
    message TEXT COMMENT '申请理由',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_team (user_id, team_id) COMMENT '用户-团队唯一约束（防止重复申请）',
    INDEX idx_team_status (team_id, status) COMMENT '团队-状态索引',
    INDEX idx_user_team (user_id, team_id) COMMENT '用户-团队索引'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='团队申请表';

