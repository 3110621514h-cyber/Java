package edu.lab.cms.aspect;

import static edu.lab.cms.common.CmsError.require;

import edu.lab.cms.service.Accounts;
import edu.lab.cms.web.SessionAccess;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class PermissionAspect {
    private final SessionAccess session;
    private final Accounts accounts;

    public PermissionAspect(SessionAccess session, Accounts accounts) {
        this.session = session;
        this.accounts = accounts;
    }

    @Before(value = "@annotation(rule)", argNames = "rule")
    public void authorize(RequiresPermission rule) {
        long id = session.user();
        require(accounts.has(id, rule.value()), 403, "当前角色没有该操作权限");
        if (rule.write()) {
            session.checkCsrf();
        }
    }
}
