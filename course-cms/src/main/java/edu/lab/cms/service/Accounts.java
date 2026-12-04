package edu.lab.cms.service;

import static edu.lab.cms.common.CmsError.require;

import edu.lab.cms.dto.CmsInput.Credentials;
import edu.lab.cms.mapper.AccountMapper;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Accounts {
    private static final String UNKNOWN_PASSWORD_HASH = PasswordHash.create(java.util.UUID.randomUUID().toString());
    private final AccountMapper mapper;
    private final AuditTrail audit;

    public Accounts(AccountMapper mapper, AuditTrail audit) {
        this.mapper = mapper;
        this.audit = audit;
    }

    @Transactional
    public long register(Credentials input) {
        mapper.create(input.username, PasswordHash.create(input.password));
        long id = Row.id(mapper.byName(input.username), "id");
        require(mapper.assign(id, "READER") == 1, 503, "读者角色尚未初始化");
        audit.record(id, "USER_REGISTER", "USER", id);
        return id;
    }

    public long authenticate(Credentials input) {
        Map<String, Object> row = mapper.byName(input.username);
        String hash = row == null ? UNKNOWN_PASSWORD_HASH : (String) row.get("passwordHash");
        boolean matches = PasswordHash.matches(input.password, hash);
        require(matches && row != null && Row.enabled(row), 401, "用户名或密码错误");
        return Row.id(row, "id");
    }

    @Transactional(readOnly = true)
    public Map<String, Object> profile(long id) {
        Map<String, Object> row = mapper.byId(id);
        require(row != null && Row.enabled(row), 401, "请重新登录");
        row.put("roles", mapper.roles(id));
        row.put("permissions", mapper.permissions(id));
        return row;
    }

    public boolean has(long id, String permission) {
        return mapper.permissions(id).contains(permission);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> list(int page, int size) {
        return AuditTrail.page(mapper.all(size, AuditTrail.offset(page, size)), mapper.count(), page, size);
    }

    public List<Map<String, Object>> roles() {
        return mapper.availableRoles();
    }

    @Transactional
    public void setRoles(long actor, long target, List<String> roles) {
        require(actor != target, 409, "管理员不能修改自己的角色");
        require(mapper.lockUser(target) != null, 404, "用户不存在");
        mapper.clearRoles(target);
        for (String role : new LinkedHashSet<>(roles)) {
            require(mapper.assign(target, role) == 1, 400, "角色不存在");
        }
        audit.record(actor, "ROLE_ASSIGN", "USER", target);
    }
}
