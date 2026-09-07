-- ============================================
-- 讲义示例数据脚本（sample_zhangsan.sql）
-- 目的：让 user 表只有讲义「成功输出」示例中的 3 条数据
--   User{id=1, username='张三', password='123', email='zhangsan@qq.com'}
--   User{id=2, username='李四', password='456', email='lisi@qq.com'}
--   User{id=3, username='王五', password='789', email='wangwu@qq.com'}
-- 注意：会清空 user 表全部现有数据
-- ============================================

USE `mybatis_db`;

-- 清空现有数据（含多次测试累积的残留）
DELETE FROM `user`;

-- 插入讲义示例 3 条
INSERT INTO `user` (`id`, `username`, `password`, `email`, `created_at`, `updated_at`) VALUES
(1, '张三', '123', 'zhangsan@qq.com', NOW(), NOW()),
(2, '李四', '456', 'lisi@qq.com', NOW(), NOW()),
(3, '王五', '789', 'wangwu@qq.com', NOW(), NOW());

-- 验证
SELECT `id`, `username`, `password`, `email` FROM `user` ORDER BY `id`;
