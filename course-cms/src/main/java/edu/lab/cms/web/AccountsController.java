package edu.lab.cms.web;

import edu.lab.cms.aspect.RequiresPermission;
import edu.lab.cms.common.Result;
import edu.lab.cms.dto.CategoryPageQuery;
import edu.lab.cms.dto.CmsInput.Credentials;
import edu.lab.cms.dto.CmsInput.Roles;
import edu.lab.cms.service.Accounts;
import edu.lab.cms.service.AuditTrail;
import java.util.List;
import java.util.Map;
import javax.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AccountsController {
    private final Accounts accounts;
    private final SessionAccess session;
    private final AuditTrail audit;

    public AccountsController(Accounts accounts, SessionAccess session, AuditTrail audit) {
        this.accounts = accounts;
        this.session = session;
        this.audit = audit;
    }

    @PostMapping("/users")
    public Result<Long> register(@Valid @RequestBody Credentials input) {
        return Result.ok(accounts.register(input));
    }

    @PostMapping("/session")
    public Result<Map<String, Object>> login(@Valid @RequestBody Credentials input) {
        long id = accounts.authenticate(input);
        Map<String, Object> profile = accounts.profile(id);
        audit.record(id, "LOGIN", "USER", id);
        profile.put("csrfToken", session.start(id));
        return Result.ok(profile);
    }

    @GetMapping("/session")
    public Result<Map<String, Object>> profile() {
        Map<String, Object> profile = accounts.profile(session.user());
        profile.put("csrfToken", session.token());
        return Result.ok(profile);
    }

    @DeleteMapping("/session")
    public Result<Void> logout() {
        long id = session.user();
        session.checkCsrf();
        audit.record(id, "LOGOUT", "USER", id);
        session.end();
        return Result.ok(null);
    }

    @GetMapping("/users")
    @RequiresPermission("user:manage")
    public Result<Map<String, Object>> users(@Valid CategoryPageQuery page) {
        return Result.ok(accounts.list(page.getPage(), page.getSize()));
    }

    @GetMapping("/roles")
    @RequiresPermission("user:manage")
    public Result<List<Map<String, Object>>> roles() {
        return Result.ok(accounts.roles());
    }

    @PutMapping("/users/{id}/roles")
    @RequiresPermission(value = "user:manage", write = true)
    public Result<Void> roles(@PathVariable("id") long id, @Valid @RequestBody Roles input) {
        accounts.setRoles(session.user(), id, input.roles);
        return Result.ok(null);
    }
}
