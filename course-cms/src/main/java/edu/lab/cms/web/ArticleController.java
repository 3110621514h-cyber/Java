package edu.lab.cms.web;

import edu.lab.cms.aspect.RequiresPermission;
import edu.lab.cms.common.CmsError;
import edu.lab.cms.common.Result;
import edu.lab.cms.dto.ArticleQuery;
import edu.lab.cms.dto.CmsInput.*;
import edu.lab.cms.service.Articles;
import edu.lab.cms.service.AuditTrail;
import java.util.Map;
import javax.validation.Valid;
import org.springframework.web.bind.annotation.*;

/**
 * 文章内容 RESTful 控制器：提供文章列表、详情、草稿维护、送审、审核、批量发布、下架与逻辑删除接口。
 */
@RestController
@RequestMapping("/api/articles")
public class ArticleController {
    private final Articles articles;
    private final SessionAccess session;
    private final AuditTrail audit;

    public ArticleController(Articles articles, SessionAccess session, AuditTrail audit) {
        this.articles = articles;
        this.session = session;
        this.audit = audit;
    }

    /** 多条件分页检索文章（按 scope 区分公开、我的稿件、待审、发布管理视图）。 */
    @GetMapping
    public Result<Map<String, Object>> list(@Valid ArticleQuery query,
                                          @RequestParam(name = "scope", defaultValue = "public") String scope) {
        return Result.ok(articles.list(query, scope, session.optionalUser()));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable("id") long id) {
        return Result.ok(articles.detail(id, session.optionalUser()));
    }

    @PostMapping
    @RequiresPermission(value = "article:edit", write = true)
    public Result<Long> create(@Valid @RequestBody ArticleForm form) {
        return Result.ok(articles.create(session.user(), form));
    }

    @PutMapping("/{id}")
    @RequiresPermission(value = "article:edit", write = true)
    public Result<Void> edit(@PathVariable("id") long id, @Valid @RequestBody ArticleForm form) {
        articles.edit(session.user(), id, form);
        return Result.ok(null);
    }

    @PostMapping("/{id}/submit")
    @RequiresPermission(value = "article:edit", write = true)
    public Result<Void> submit(@PathVariable("id") long id, @Valid @RequestBody Version form) {
        articles.submit(session.user(), id, form.version);
        return Result.ok(null);
    }

    /** 异人审核稿件：支持通过后直接发布（publishNow=true）或进入待发布队列（APPROVED）。 */
    @PostMapping("/{id}/review")
    @RequiresPermission(value = "article:review", write = true)
    public Result<Void> review(@PathVariable("id") long id, @Valid @RequestBody Review form) {
        articles.review(session.user(), id, form.version, form.approved, Boolean.TRUE.equals(form.publishNow));
        return Result.ok(null);
    }

    /** 批量发布已通过稿件：整批失败回滚后，在外层单独落库 REJECTED 审计记录。 */
    @PostMapping("/publish-batch")
    @RequiresPermission(value = "article:publish", write = true)
    public Result<Void> publish(@Valid @RequestBody Batch form) {
        long actor = session.user();
        try {
            articles.publish(actor, form.items);
        } catch (CmsError error) {
            audit.add(actor, "ARTICLE_PUBLISH_BATCH", "ARTICLE", null, "REJECTED");
            throw error;
        }
        return Result.ok(null);
    }

    @PostMapping("/{id}/offline")
    @RequiresPermission(value = "article:publish", write = true)
    public Result<Void> offline(@PathVariable("id") long id, @Valid @RequestBody Version form) {
        articles.offline(session.user(), id, form.version);
        return Result.ok(null);
    }

    /** 逻辑删除草稿/退回/下架稿件（需携带乐观锁版本号）。 */
    @DeleteMapping("/{id}")
    @RequiresPermission(value = "article:edit", write = true)
    public Result<Void> delete(@PathVariable("id") long id, @Valid @RequestBody Version form) {
        articles.delete(session.user(), id, form.version);
        return Result.ok(null);
    }
}
