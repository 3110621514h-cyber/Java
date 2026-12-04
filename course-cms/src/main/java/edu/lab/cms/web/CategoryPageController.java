package edu.lab.cms.web;

import edu.lab.cms.common.Result;
import edu.lab.cms.dto.CategoryPageQuery;
import edu.lab.cms.dto.PageResult;
import edu.lab.cms.entity.Category;
import edu.lab.cms.service.CategoryCatalog;
import javax.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CategoryPageController {
    private final CategoryCatalog catalog;

    public CategoryPageController(CategoryCatalog catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/api/demo/category-page")
    public Result<PageResult<Category>> page(@Valid CategoryPageQuery query) {
        return Result.ok(new PageResult<>(catalog.pageEnabledRoots(query)));
    }
}
