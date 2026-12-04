package edu.lab.cms.service;

import edu.lab.cms.mapper.AuditMapper;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditTrail {
    private final AuditMapper mapper;

    public AuditTrail(AuditMapper mapper) {
        this.mapper = mapper;
    }

    public void record(Long user, String action, String type, Long id) {
        add(user, action, type, id, "SUCCESS");
    }

    public void add(Long user, String action, String type, Long id, String outcome) {
        String request = MDC.get("requestId");
        mapper.add(user, action, type, id, outcome, request == null ? UUID.randomUUID().toString() : request);
    }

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
