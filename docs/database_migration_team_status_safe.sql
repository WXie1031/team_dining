-- 团队状态管理迁移脚本（安全版本 - 自动检查字段是否存在）
-- 执行此脚本以添加团队状态字段和申请表
-- 此版本会自动检查字段是否已存在，避免重复添加错误

-- 1. 给team表添加status字段（如果不存在）
SET @dbname = DATABASE();
SET @tablename = 'team';
SET @columnname = 'status';
SET @preparedStatement = (SELECT IF(
  (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE
      (TABLE_SCHEMA = @dbname)
      AND (TABLE_NAME = @tablename)
      AND (COLUMN_NAME = @columnname)
  ) > 0,
  'SELECT ''status字段已存在，跳过添加'' AS message',  -- 字段已存在
  CONCAT('ALTER TABLE ', @tablename, ' ADD COLUMN ', @columnname, ' VARCHAR(32) NOT NULL DEFAULT ''ACTIVE'' COMMENT ''团队状态：ACTIVE（活跃）、DISSOLVED（已解散）''')
));
PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- 2. 创建团队申请表（如果不存在）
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

-- 验证迁移结果
SELECT '迁移完成！' AS message;
SELECT 'team表status字段检查：' AS check_message;
SHOW COLUMNS FROM team LIKE 'status';
SELECT 'team_application表检查：' AS check_message;
SHOW TABLES LIKE 'team_application';

