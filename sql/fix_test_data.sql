-- ============================================
-- 测试数据修复脚本（fix_test_data.sql）· 可重复执行
-- 目的：把 user 表恢复为初始化脚本 mybatis_db.sql 定义的干净状态（id=1~10）
-- 每次重跑 MybatisTest 前执行本脚本即可，重复执行无副作用
-- ============================================

USE `mybatis_db`;

-- 1) 清除测试运行产生的重复数据（幂等测试使用「前缀+时间戳」动态用户名，按前缀清理）
DELETE FROM `user`
WHERE `username` LIKE '测试用户%'
   OR `username` LIKE 'TomCat%'
   OR `username` LIKE '更新测试%'
   OR `username` LIKE '更新后的用户名%'
   OR `username` LIKE '删除测试%'
   OR `username` LIKE 'Test_annotation_add%'
   OR `username` LIKE '注解更新测试%'
   OR `username` LIKE 'Test_annotation_update%'
   OR `username` LIKE '注解删除测试%'
   OR `username` LIKE 'batch_p_%'
   OR `username` LIKE 'batch_q_%';

-- 2) 保证 id=1 存在（先删后插，避免主键冲突）
DELETE FROM `user` WHERE `id` = 1;
INSERT INTO `user` (`id`, `username`, `password`, `email`, `created_at`, `updated_at`)
VALUES (1, 'testuser1', 'password123', 'testuser1@example.com', NOW(), NOW());

-- 3) 验证：应输出 id 1~10 共 10 条
SELECT `id`, `username` FROM `user` ORDER BY `id`;
