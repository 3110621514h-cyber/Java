package edu.lab.cms.web;

import static edu.lab.cms.common.CmsError.require;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import org.springframework.stereotype.Component;

@Component
public class SessionAccess {
    private final HttpServletRequest request;

    public SessionAccess(HttpServletRequest request) {
        this.request = request;
    }

    public Long optionalUser() {
        HttpSession session = request.getSession(false);
        return session == null ? null : (Long) session.getAttribute("userId");
    }

    public long user() {
        Long id = optionalUser();
        require(id != null, 401, "请先登录");
        return id;
    }

    public String start(long id) {
        end();
        HttpSession session = request.getSession(true);
        session.setMaxInactiveInterval(1800);
        session.setAttribute("userId", id);
        String token = UUID.randomUUID().toString();
        session.setAttribute("csrf", token);
        return token;
    }

    public String token() {
        HttpSession session = request.getSession(false);
        return session == null ? null : (String) session.getAttribute("csrf");
    }

    public void checkCsrf() {
        String expected = token();
        String actual = request.getHeader("X-CSRF-Token");
        require(expected != null && actual != null && MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8), actual.getBytes(StandardCharsets.UTF_8)),
                403, "请求令牌无效，请重新登录");
    }

    public void end() {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }
}
