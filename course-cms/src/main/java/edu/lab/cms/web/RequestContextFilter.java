package edu.lab.cms.web;

import java.io.IOException;
import java.util.UUID;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 全局请求上下文过滤器：
 * 为每次 HTTP 请求生成唯一 requestId 写入 MDC 与响应头，并附加安全响应头与禁用 API 缓存。
 */
public class RequestContextFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        String id = UUID.randomUUID().toString();
        response.setHeader("X-Request-ID", id);
        // 安全响应头：禁用 MIME 嗅探与跨站 iframe 嵌套，限制脚本来源
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Content-Security-Policy", "default-src 'self'; object-src 'none'; frame-ancestors 'none'; base-uri 'self'");
        if (request.getServletPath().startsWith("/api/")) {
            response.setHeader("Cache-Control", "no-store");
        }
        MDC.put("requestId", id); // 供 AuditTrail 与日志系统关联同一请求的全部操作记录
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove("requestId");
        }
    }
}
