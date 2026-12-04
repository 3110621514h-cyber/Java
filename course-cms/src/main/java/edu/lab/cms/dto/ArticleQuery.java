package edu.lab.cms.dto;

import javax.validation.constraints.Pattern;
import javax.validation.constraints.Positive;
import javax.validation.constraints.Size;

public class ArticleQuery extends CategoryPageQuery {
    private String q;
    private Long categoryId;
    private String author;
    private String status;
    private String sort = "updated";

    @Size(max = 100)
    public String getQ() { return q; }
    public void setQ(String q) { this.q = q; }

    @Positive
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }

    @Size(max = 64)
    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }

    @Pattern(regexp = "DRAFT|PENDING|APPROVED|REJECTED|PUBLISHED|OFFLINE", message = "文章状态无效")
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    @Pattern(regexp = "updated|published|title", message = "排序字段无效")
    public String getSort() { return sort; }
    public void setSort(String sort) { this.sort = sort; }
}
