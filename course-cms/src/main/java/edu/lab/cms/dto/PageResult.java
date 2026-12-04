package edu.lab.cms.dto;

import com.baomidou.mybatisplus.core.metadata.IPage;
import java.util.List;

/** 对外分页字段，独立于 MyBatis-Plus 的内部配置。 */
public class PageResult<T> {
    private final IPage<T> page;

    public PageResult(IPage<T> page) {
        this.page = page;
    }

    public List<T> getRecords() {
        return page.getRecords();
    }

    public long getTotal() {
        return page.getTotal();
    }

    public long getSize() {
        return page.getSize();
    }

    public long getCurrent() {
        return page.getCurrent();
    }

    public long getPages() {
        return page.getPages();
    }
}
