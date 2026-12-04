package edu.lab.cms.service;

import edu.lab.cms.mapper.AccountMapper;
import java.util.Map;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class AdminBootstrap {
    private final AccountMapper mapper;
    private final Environment environment;
    private final TransactionTemplate transaction;

    public AdminBootstrap(AccountMapper mapper, Environment environment, PlatformTransactionManager manager) {
        this.mapper = mapper;
        this.environment = environment;
        this.transaction = new TransactionTemplate(manager);
    }

    @EventListener
    public void initialize(ContextRefreshedEvent event) {
        String password = environment.getProperty("CMS_ADMIN_PASSWORD");
        if (event.getApplicationContext().getParent() != null || password == null) {
            return;
        }
        String name = environment.getProperty("CMS_ADMIN_USER", "cms_admin");
        if (!name.matches("[A-Za-z0-9_]{3,32}") || password.length() < 10 || password.length() > 128) {
            throw new IllegalStateException("Invalid initial administrator configuration");
        }
        transaction.executeWithoutResult(status -> {
            Map<String, Object> existing = mapper.byName(name);
            if (existing == null) {
                mapper.create(name, PasswordHash.create(password));
                if (mapper.assign(Row.id(mapper.byName(name), "id"), "ADMIN") != 1) {
                    throw new IllegalStateException("Run sql/init.sql to seed the ADMIN role");
                }
            } else if (!mapper.roles(Row.id(existing, "id")).contains("ADMIN")) {
                throw new IllegalStateException("Initial administrator name already belongs to a different account");
            }
        });
    }
}
