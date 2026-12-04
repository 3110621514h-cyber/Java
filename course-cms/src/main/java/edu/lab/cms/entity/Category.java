package edu.lab.cms.entity;

import com.baomidou.mybatisplus.annotation.TableName;

/** 分页示例使用的启用根分类投影。 */
@TableName("cms_category")
public class Category {
    private Long id;
    private Long parentId;
    private String slug;
    private String name;
    private Integer sortOrder;
    private Boolean enabled;

    public Long getId() {
        return id;
    }

    public Long getParentId() {
        return parentId;
    }

    public String getSlug() {
        return slug;
    }

    public String getName() {
        return name;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public Boolean getEnabled() {
        return enabled;
    }
}
