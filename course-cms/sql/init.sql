CREATE DATABASE IF NOT EXISTS course_cms CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE course_cms;

CREATE TABLE IF NOT EXISTS cms_user (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(64) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    UNIQUE KEY uq_user_username (username)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS cms_role (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(48) NOT NULL,
    name VARCHAR(64) NOT NULL,
    UNIQUE KEY uq_role_code (code)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS cms_permission (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(80) NOT NULL,
    UNIQUE KEY uq_permission_code (code)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS cms_user_role (
    user_id BIGINT UNSIGNED NOT NULL,
    role_id BIGINT UNSIGNED NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_role_user FOREIGN KEY (user_id) REFERENCES cms_user (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_role_role FOREIGN KEY (role_id) REFERENCES cms_role (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS cms_role_permission (
    role_id BIGINT UNSIGNED NOT NULL,
    permission_id BIGINT UNSIGNED NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_role_permission_role FOREIGN KEY (role_id) REFERENCES cms_role (id) ON DELETE CASCADE,
    CONSTRAINT fk_role_permission_permission FOREIGN KEY (permission_id) REFERENCES cms_permission (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS cms_category (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    parent_id BIGINT UNSIGNED NULL,
    slug VARCHAR(80) NOT NULL,
    name VARCHAR(100) NOT NULL,
    sort_order INT UNSIGNED NOT NULL DEFAULT 0,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    UNIQUE KEY uq_category_slug (slug),
    KEY ix_category_tree (parent_id, sort_order, id),
    CONSTRAINT fk_category_parent FOREIGN KEY (parent_id) REFERENCES cms_category (id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS cms_article (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    category_id BIGINT UNSIGNED NOT NULL,
    author_id BIGINT UNSIGNED NOT NULL,
    reviewer_id BIGINT UNSIGNED NULL,
    title VARCHAR(180) NOT NULL,
    body MEDIUMTEXT NOT NULL,
    status VARCHAR(16) CHARACTER SET ascii COLLATE ascii_bin NOT NULL DEFAULT 'DRAFT',
    version INT UNSIGNED NOT NULL DEFAULT 0,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    published_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    KEY ix_article_listing (deleted, status, updated_at, id),
    KEY ix_article_category_listing (category_id, deleted, status, updated_at, id),
    CONSTRAINT ck_article_status CHECK (status IN ('DRAFT', 'PENDING', 'APPROVED', 'REJECTED', 'PUBLISHED', 'OFFLINE')),
    CONSTRAINT fk_article_category FOREIGN KEY (category_id) REFERENCES cms_category (id),
    CONSTRAINT fk_article_author FOREIGN KEY (author_id) REFERENCES cms_user (id),
    CONSTRAINT fk_article_reviewer FOREIGN KEY (reviewer_id) REFERENCES cms_user (id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS cms_operation_log (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    actor_id BIGINT UNSIGNED NULL,
    action_code VARCHAR(64) NOT NULL,
    target_type VARCHAR(32) NOT NULL,
    target_id BIGINT UNSIGNED NULL,
    outcome VARCHAR(16) NOT NULL,
    request_id VARCHAR(64) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    KEY ix_log_actor_time (actor_id, created_at, id),
    KEY ix_log_request (request_id),
    CONSTRAINT fk_log_actor FOREIGN KEY (actor_id) REFERENCES cms_user (id) ON DELETE SET NULL
) ENGINE=InnoDB;

INSERT INTO cms_category (slug, name, sort_order)
SELECT 'announcements', '公告', 10
WHERE NOT EXISTS (SELECT 1 FROM cms_category WHERE slug = 'announcements');

INSERT INTO cms_category (slug, name, sort_order)
SELECT 'guides', '使用指南', 20
WHERE NOT EXISTS (SELECT 1 FROM cms_category WHERE slug = 'guides');

INSERT IGNORE INTO cms_role (code, name) VALUES
('READER','读者'), ('EDITOR','编辑'), ('REVIEWER','审核员'), ('PUBLISHER','发布员'), ('ADMIN','管理员');

INSERT IGNORE INTO cms_permission (code, name) VALUES
('article:edit','编辑稿件'), ('article:review','审核稿件'), ('article:publish','发布与下架'),
('category:manage','维护分类'), ('user:manage','分配角色'), ('audit:read','查看操作日志');

INSERT IGNORE INTO cms_role_permission (role_id, permission_id)
SELECT r.id, p.id FROM cms_role r CROSS JOIN cms_permission p
WHERE r.code = 'ADMIN'
   OR (r.code = 'EDITOR' AND p.code = 'article:edit')
   OR (r.code = 'REVIEWER' AND p.code = 'article:review')
   OR (r.code = 'PUBLISHER' AND p.code = 'article:publish');
