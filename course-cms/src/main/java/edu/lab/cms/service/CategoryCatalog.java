package edu.lab.cms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.lab.cms.dto.CategoryPageQuery;
import edu.lab.cms.entity.Category;
import edu.lab.cms.mapper.CategoryMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryCatalog {
    private final CategoryMapper mapper;

    public CategoryCatalog(CategoryMapper mapper) {
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public Page<Category> pageEnabledRoots(CategoryPageQuery query) {
        LambdaQueryWrapper<Category> filters = Wrappers.lambdaQuery(Category.class)
                .isNull(Category::getParentId)
                .eq(Category::getEnabled, true)
                .orderByAsc(Category::getSortOrder)
                .orderByAsc(Category::getId);
        return mapper.selectPage(new Page<>(query.getPage(), query.getSize()), filters);
    }
}
