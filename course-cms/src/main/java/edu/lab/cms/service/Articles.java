package edu.lab.cms.service;

import static edu.lab.cms.common.CmsError.require;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.lab.cms.dto.ArticleQuery;
import edu.lab.cms.dto.CmsInput.ArticleForm;
import edu.lab.cms.dto.CmsInput.Item;
import edu.lab.cms.mapper.ArticleMapper;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Articles {
    private final ArticleMapper mapper;
    private final Categories categories;
    private final Accounts accounts;
    private final AuditTrail audit;

    public Articles(ArticleMapper mapper, Categories categories, Accounts accounts, AuditTrail audit) {
        this.mapper = mapper;
        this.categories = categories;
        this.accounts = accounts;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> list(ArticleQuery query, String scope, Long actor) {
        String permission;
        switch (scope) {
            case "mine": permission = "article:edit"; break;
            case "review": permission = "article:review"; break;
            case "publish": permission = "article:publish"; break;
            default: permission = null;
        }
        require(permission != null || "public".equals(scope), 400, "文章列表范围无效");
        if (permission != null) {
            require(actor != null, 401, "请先登录");
            require(accounts.has(actor, permission), 403, "当前角色没有查看权限");
        }
        long count = mapper.count(query, scope, actor);
        int page = query.getPage();
        int size = query.getSize();
        List<Map<String, Object>> items = count <= AuditTrail.offset(page, size)
                ? Collections.emptyList()
                : mapper.list(new Page<>(page, size, false), query, scope, actor);
        return AuditTrail.page(items, count, page, size);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> detail(long id, Long actor) {
        Map<String, Object> visible = mapper.detail(id, true);
        if (visible != null) {
            return visible;
        }
        require(actor != null, 404, "文章不存在");
        Map<String, Object> internal = mapper.detail(id, false);
        require(internal != null, 404, "文章不存在");
        boolean mine = actor.equals(Row.id(internal, "authorId"));
        String status = (String) internal.get("status");
        boolean canRead = (mine && accounts.has(actor, "article:edit"))
                || (!mine && "PENDING".equals(status) && accounts.has(actor, "article:review"))
                || (Arrays.asList("APPROVED", "PUBLISHED").contains(status) && accounts.has(actor, "article:publish"));
        require(canRead, 404, "文章不存在");
        return internal;
    }

    @Transactional
    public long create(long actor, ArticleForm form) {
        categories.requireActive(categories.lockedTree(), form.categoryId);
        Map<String, Object> key = new HashMap<>();
        mapper.create(actor, form, key);
        long id = Row.id(key, "id");
        audit.record(actor, "ARTICLE_CREATE", "ARTICLE", id);
        return id;
    }

    @Transactional
    public void edit(long actor, long id, ArticleForm form) {
        require(form.version != null, 400, "编辑时必须提供版本");
        requireOwner(actor, id);
        categories.requireActive(categories.lockedTree(), form.categoryId);
        require(mapper.edit(id, actor, form) == 1, 409, "稿件状态或版本已变化，请刷新");
        audit.record(actor, "ARTICLE_EDIT", "ARTICLE", id);
    }

    @Transactional
    public void submit(long actor, long id, int version) {
        requireOwner(actor, id);
        move(actor, id, version, "DRAFT", "PENDING", null, "ARTICLE_SUBMIT");
    }

    @Transactional
    public void review(long actor, long id, int version, boolean approve) {
        review(actor, id, version, approve, false);
    }

    @Transactional
    public void review(long actor, long id, int version, boolean approve, boolean publishNow) {
        Map<String, Object> row = current(id);
        require(!Objects.equals(Row.id(row, "authorId"), actor), 403, "不能审核自己的稿件");
        if (approve && publishNow) {
            categories.requireActive(categories.lockedTree(), Row.id(row, "categoryId"));
            move(actor, id, version, "PENDING", "PUBLISHED", actor, "ARTICLE_APPROVE");
            audit.record(actor, "ARTICLE_PUBLISH", "ARTICLE", id);
            return;
        }
        move(actor, id, version, "PENDING", approve ? "APPROVED" : "REJECTED", actor,
                approve ? "ARTICLE_APPROVE" : "ARTICLE_REJECT");
    }

    @Transactional
    public void publish(long actor, List<Item> items) {
        Map<Long, Map<String, Object>> tree = categories.lockedTree();
        Map<Long, Integer> versions = new TreeMap<>();
        for (Item item : items) {
            require(versions.put(item.id, item.version) == null, 400, "批次中有重复文章编号");
        }
        for (Map.Entry<Long, Integer> item : versions.entrySet()) {
            long id = item.getKey();
            categories.requireActive(tree, Row.id(current(id), "categoryId"));
            move(actor, id, item.getValue(), "APPROVED", "PUBLISHED", null, "ARTICLE_PUBLISH");
        }
    }

    @Transactional
    public void offline(long actor, long id, int version) {
        move(actor, id, version, "PUBLISHED", "OFFLINE", null, "ARTICLE_OFFLINE");
    }

    @Transactional
    public void delete(long actor, long id, int version) {
        requireOwner(actor, id);
        require(mapper.delete(id, actor, version) == 1, 409, "稿件状态或版本已变化，请刷新");
        audit.record(actor, "ARTICLE_DELETE", "ARTICLE", id);
    }

    private void move(long actor, long id, int version, String previous, String next, Long reviewer, String action) {
        require(mapper.transition(id, version, previous, next, reviewer) == 1, 409, "稿件状态或版本已变化，请刷新");
        audit.record(actor, action, "ARTICLE", id);
    }

    private Map<String, Object> current(long id) {
        Map<String, Object> row = mapper.current(id);
        require(row != null, 404, "文章不存在");
        return row;
    }

    private void requireOwner(long actor, long id) {
        require(Objects.equals(Row.id(current(id), "authorId"), actor), 403, "只有作者可以修改稿件");
    }
}
