package edu.lab.cms.service;

import static edu.lab.cms.common.CmsError.require;

import edu.lab.cms.dto.CmsInput.Credentials;
import edu.lab.cms.mapper.AccountMapper;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 用户账号与 RBAC 角色权限服务：负责注册、密码校验、身份档案查询与角色动态分配。
 */
@Service
public class Accounts {
    // 用户名不存在时用于恒定耗时校验的占位哈希，防止枚举账号
    private static final String UNKNOWN_PASSWORD_HASH = PasswordHash.create(java.util.UUID.randomUUID().toString());
    private final AccountMapper mapper;
    private final AuditTrail audit;

    public Accounts(AccountMapper mapper, AuditTrail audit) {
        this.mapper = mapper;
        this.audit = audit;
    }

    /** 注册新读者账号：PBKDF2 加盐存储密码，并自动授予默认 READER 角色。 */
    @Transactional
    public long register(Credentials input) {
        mapper.create(input.username, PasswordHash.create(input.password));
        long id = Row.id(mapper.byName(input.username), "id");
        require(mapper.assign(id, "READER") == 1, 503, "读者角色尚未初始化");
        audit.record(id, "USER_REGISTER", "USER", id);
        return id;
    }

    /** 登录认证：校验 PBKDF2 密码哈希与账号启用状态，失败统一返回 401。 */
    public long authenticate(Credentials input) {
        Map<String, Object> row = mapper.byName(input.username);
        String hash = row == null ? UNKNOWN_PASSWORD_HASH : (String) row.get("passwordHash");
        boolean matches = PasswordHash.matches(input.password, hash);
        require(matches && row != null && Row.enabled(row), 401, "用户名或密码错误");
        return Row.id(row, "id");
    }

    /** 查询当前登录用户的基本信息、已分配角色及展开后的权限码集合。 */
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

    /** 管理员为用户重新分配角色（禁止修改自身角色以防失去管理权限）。 */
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
