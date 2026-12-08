package edu.lab.cms.service;

import edu.lab.cms.mapper.AuditMapper;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 业务操作审计日志服务：记录关键动作、执行结果与 MDC 链路 requestId，并提供多条件分页检索。
 */
@Service
public class AuditTrail {
    private final AuditMapper mapper;

    public AuditTrail(AuditMapper mapper) {
        this.mapper = mapper;
    }

    /** 记录成功类业务操作日志。 */
    public void record(Long user, String action, String type, Long id) {
        add(user, action, type, id, "SUCCESS");
    }

    /** 写入自定义结果（如 SUCCESS / REJECTED）的审计记录，自动绑定当前请求 requestId。 */
    public void add(Long user, String action, String type, Long id, String outcome) {
        String request = MDC.get("requestId");
        mapper.add(user, action, type, id, outcome, request == null ? UUID.randomUUID().toString() : request);
    }

    /** 按操作人、动作类型与起止日期分页查询审计日志。 */
    @Transactional(readOnly = true)
    public Map<String, Object> list(Long actor, String action, String from, String until, int page, int size) {
        return page(mapper.list(actor, action, from, until, size, offset(page, size)),
                mapper.count(actor, action, from, until), page, size);
    }

    static long offset(int page, int size) {
        return (page - 1L) * size;
    }

    static Map<String, Object> page(List<?> rows, long count, int page, int size) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("records", rows);
        result.put("total", count);
        result.put("current", page);
        result.put("size", size);
        result.put("pages", (count + size - 1) / size);
        return result;
    }
}
