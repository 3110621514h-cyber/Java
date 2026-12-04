USE course_cms;

-- Test data stays in the current connection and does not modify the CMS.
CREATE TEMPORARY TABLE cms_bench_article (
    id BIGINT UNSIGNED PRIMARY KEY,
    category_id INT NOT NULL,
    deleted BOOLEAN NOT NULL,
    status VARCHAR(16) NOT NULL,
    updated_at DATETIME NOT NULL,
    KEY ix_article_category_listing (category_id, deleted, status, updated_at, id)
) ENGINE=InnoDB;

INSERT INTO cms_bench_article (id, category_id, deleted, status, updated_at)
WITH digits(v) AS (
    SELECT 0 UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
    UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9
), numbers(n) AS (
    SELECT a.v + b.v*10 + c.v*100 + d.v*1000 + e.v*10000
    FROM digits a CROSS JOIN digits b CROSS JOIN digits c CROSS JOIN digits d CROSS JOIN digits e
    WHERE e.v < 2
)
SELECT n+1,MOD(n,25)+1,MOD(n,9)=0,
       IF(MOD(FLOOR(n/25),3)=0,'DRAFT','PUBLISHED'),
       DATE_ADD('2026-01-01 00:00:00',INTERVAL n SECOND)
FROM numbers;

SELECT COUNT(*) AS sample_rows FROM cms_bench_article;

SELECT 'comparison_without_composite_index' AS scenario;
EXPLAIN ANALYZE
SELECT id, updated_at FROM cms_bench_article IGNORE INDEX (ix_article_category_listing)
WHERE category_id=3 AND deleted=0 AND status='PUBLISHED'
ORDER BY updated_at DESC,id DESC LIMIT 20;

SELECT 'comparison_with_composite_index' AS scenario;
EXPLAIN ANALYZE
SELECT id, updated_at FROM cms_bench_article
WHERE category_id=3 AND deleted=0 AND status='PUBLISHED'
ORDER BY updated_at DESC,id DESC LIMIT 20;

DROP TEMPORARY TABLE cms_bench_article;
