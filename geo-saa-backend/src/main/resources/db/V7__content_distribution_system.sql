-- ============================================================
-- V7__content_distribution_system.sql
-- 平台内容一键分发系统
-- 创建时间: 2026-10-16
-- ============================================================

-- 1. 平台账号配置表
CREATE TABLE IF NOT EXISTS `distribute_platform_account` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `tenant_id` BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID',
    `platform_code` VARCHAR(64) NOT NULL COMMENT '平台编码（weixin/weibo/xiaohongshu等）',
    `platform_name` VARCHAR(128) NOT NULL COMMENT '平台名称',
    `account_name` VARCHAR(128) NOT NULL COMMENT '账号名称',
    `api_key` VARCHAR(512) DEFAULT NULL COMMENT 'API Key',
    `api_secret` VARCHAR(512) DEFAULT NULL COMMENT 'API Secret',
    `access_token` TEXT DEFAULT NULL COMMENT '访问令牌',
    `refresh_token` VARCHAR(512) DEFAULT NULL COMMENT '刷新令牌',
    `api_endpoint` VARCHAR(512) DEFAULT NULL COMMENT 'API地址（自定义覆盖）',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0-禁用 1-启用',
    `remark` VARCHAR(512) DEFAULT NULL COMMENT '备注',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_platform_code` (`platform_code`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='分发平台账号配置表';

-- 2. 增强分发任务表（添加批量分发和结果追踪字段）
ALTER TABLE `distribute_task`
    ADD COLUMN `batch_id` VARCHAR(64) DEFAULT NULL COMMENT '批量任务ID（一键多平台分发）' AFTER `task_name`,
    ADD COLUMN `publish_url` VARCHAR(1024) DEFAULT NULL COMMENT '发布成功后的内容链接' AFTER `result_info`,
    ADD COLUMN `platform_response` TEXT DEFAULT NULL COMMENT '平台API响应原始数据' AFTER `publish_url`,
    ADD COLUMN `retry_count` INT DEFAULT 0 COMMENT '重试次数' AFTER `platform_response`,
    ADD COLUMN `error_message` VARCHAR(1024) DEFAULT NULL COMMENT '错误信息' AFTER `retry_count`;

-- 3. 添加索引
ALTER TABLE `distribute_task` ADD INDEX `idx_batch_id` (`batch_id`);
ALTER TABLE `distribute_task` ADD INDEX `idx_status` (`status`);

-- 4. 预置平台账号配置示例（用户需自行填写真实API Key）
INSERT INTO `distribute_platform_account` (`platform_code`, `platform_name`, `account_name`, `status`, `remark`) VALUES
('weixin', '微信公众号', '请配置公众号', 0, '需配置AppID和AppSecret'),
('weibo', '微博', '请配置微博账号', 0, '需配置AppKey和AppSecret'),
('xiaohongshu', '小红书', '请配置小红书账号', 0, '需配置API Key'),
('zhihu', '知乎', '请配置知乎账号', 0, '需配置OAuth Token'),
('baijia', '百家号', '请配置百家号', 0, '需配置API Key'),
('toutiao', '今日头条', '请配置头条号', 0, '需配置API Key'),
('bilibili', 'B站', '请配置B站账号', 0, '需配置SESSDATA和CSRF'),
('douyin', '抖音', '请配置抖音号', 0, '需配置开放平台API'),
('csdn', 'CSDN', '请配置CSDN账号', 0, '需配置API Token'),
('juejin', '掘金', '请配置掘金账号', 0, '需配置Cookie'),
('jianshu', '简书', '请配置简书账号', 0, '需配置Cookie'),
('sohu', '搜狐号', '请配置搜狐号', 0, '需配置API Key'),
('netease', '网易号', '请配置网易号', 0, '需配置API Key'),
('dayu', '大鱼号', '请配置大鱼号', 0, '需配置API Key'),
('qq', '企鹅号', '请配置企鹅号', 0, '需配置API Key');
