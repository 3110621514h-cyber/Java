package edu.lab.cms.service;

import static edu.lab.cms.common.CmsError.require;

import edu.lab.cms.dto.CmsInput.CategoryForm;
import edu.lab.cms.entity.Category;
import edu.lab.cms.mapper.CategoryMapper;
import edu.lab.cms.mapper.ContentCategoryMapper;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Categories {
    private final ContentCategoryMapper mapper;
    private final CategoryMapper categoryMapper;
    private final AuditTrail audit;

    public Categories(ContentCategoryMapper mapper, CategoryMapper categoryMapper, AuditTrail audit) {
        this.mapper = mapper;
        this.categoryMapper = categoryMapper;
        this.audit = audit;
    }

    public List<Map<String, Object>> tree(boolean management) {
        List<Map<String, Object>> ordered = management ? mapper.all() : mapper.visible();
        Map<Long, Map<String, Object>> rows = index(ordered);
        Map<Long, List<Map<String, Object>>> children = new HashMap<>();
        List<Map<String, Object>> roots = new ArrayList<>();
        for (Map<String, Object> row : ordered) {
            List<Map<String, Object>> descendants = new ArrayList<>();
            children.put(Row.id(row, "id"), descendants);
            row.put("children", descendants);
        }
        for (Map<String, Object> row : rows.values()) {
            Long parent = Row.id(row, "parentId");
            if (parent == null) {
                roots.add(row);
            } else if (children.containsKey(parent)) {
                children.get(parent).add(row);
            }
        }
        return roots;
    }

    @Transactional
    public long save(long actor, Long id, CategoryForm form) {
        Map<Long, Map<String, Object>> rows = index(mapper.locked());
        if (id != null) {
            require(rows.containsKey(id), 404, "分类不存在");
        }
        Long ancestor = form.parentId;
        while (ancestor != null) {
            require(!ancestor.equals(id), 409, "分类不能移到自身或其子分类下");
            Map<String, Object> row = rows.get(ancestor);
            require(row != null, 404, "父分类不存在");
            ancestor = Row.id(row, "parentId");
        }
        Category entity = new Category();
        entity.setId(id);
        entity.setParentId(form.parentId);
        entity.setName(form.name);
        entity.setSlug(form.slug);
        entity.setSortOrder(form.sortOrder);
        entity.setEnabled(form.enabled);
        if (id == null) {
            categoryMapper.insert(entity);
            id = entity.getId();
            audit.record(actor, "CATEGORY_CREATE", "CATEGORY", id);
        } else {
            categoryMapper.updateById(entity);
            audit.record(actor, "CATEGORY_UPDATE", "CATEGORY", id);
        }
        return id;
    }

    @Transactional
    public void delete(long actor, long id) {
        require(mapper.delete(id) == 1, 404, "分类不存在");
        audit.record(actor, "CATEGORY_DELETE", "CATEGORY", id);
    }

    Map<Long, Map<String, Object>> lockedTree() {
        return index(mapper.locked());
    }

    void requireActive(Map<Long, Map<String, Object>> tree, long id) {
        Long ancestor = id;
        while (ancestor != null) {
            Map<String, Object> category = tree.get(ancestor);
            require(category != null && Row.enabled(category), 409, "分类或其上级已停用或不存在");
            ancestor = Row.id(category, "parentId");
        }
    }

    private Map<Long, Map<String, Object>> index(List<Map<String, Object>> rows) {
        Map<Long, Map<String, Object>> indexed = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            indexed.put(Row.id(row, "id"), row);
        }
        return indexed;
    }
}
