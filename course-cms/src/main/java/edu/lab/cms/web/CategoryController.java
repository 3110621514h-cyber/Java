package edu.lab.cms.web;

import edu.lab.cms.aspect.RequiresPermission;
import edu.lab.cms.common.Result;
import edu.lab.cms.dto.CmsInput.CategoryForm;
import edu.lab.cms.service.Categories;
import java.util.List;
import java.util.Map;
import javax.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class CategoryController {
    private final Categories categories;
    private final SessionAccess session;

    public CategoryController(Categories categories, SessionAccess session) {
        this.categories = categories;
        this.session = session;
    }

    @GetMapping("/categories")
    public Result<List<Map<String, Object>>> tree() {
        return Result.ok(categories.tree(false));
    }

    @GetMapping("/manage/categories")
    @RequiresPermission("category:manage")
    public Result<List<Map<String, Object>>> manage() {
        return Result.ok(categories.tree(true));
    }

    @PostMapping("/categories")
    @RequiresPermission(value = "category:manage", write = true)
    public Result<Long> create(@Valid @RequestBody CategoryForm form) {
        return Result.ok(categories.save(session.user(), null, form));
    }

    @PutMapping("/categories/{id}")
    @RequiresPermission(value = "category:manage", write = true)
    public Result<Long> update(@PathVariable("id") long id, @Valid @RequestBody CategoryForm form) {
        return Result.ok(categories.save(session.user(), id, form));
    }

    @DeleteMapping("/categories/{id}")
    @RequiresPermission(value = "category:manage", write = true)
    public Result<Void> delete(@PathVariable("id") long id) {
        categories.delete(session.user(), id);
        return Result.ok(null);
    }
}
