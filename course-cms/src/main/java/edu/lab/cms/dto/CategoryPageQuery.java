package edu.lab.cms.dto;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;

public class CategoryPageQuery {
    @Min(value = 1, message = "页码至少为 1")
    @Max(value = 10000, message = "页码最多为 10000")
    private int page = 1;

    @Min(value = 1, message = "每页至少为 1 条")
    @Max(value = 100, message = "每页最多为 100 条")
    private int size = 20;

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }
}
