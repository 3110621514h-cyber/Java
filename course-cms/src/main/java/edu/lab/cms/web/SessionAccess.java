package edu.lab.cms.web;

import static edu.lab.cms.common.CmsError.require;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import org.springframework.stereotype.Component;

/**
 * 会话与 CSRF 令牌管理工具：负责登录态读写、会话轮换以及写请求令牌常量时间比对。
 */
@Component
public class SessionAccess {
    private final HttpServletRequest request;

    public SessionAccess(HttpServletRequest request) {
        this.request = request;
    }

    /** 获取当前登录用户 ID；匿名访客返回 null。 */
    public Long optionalUser() {
        HttpSession session = request.getSession(false);
        return session == null ? null : (Long) session.getAttribute("userId");
    }

    /** 强制获取当前登录用户 ID，未登录直接抛出 401。 */
    public long user() {
        Long id = optionalUser();
        require(id != null, 401, "请先登录");
        return id;
    }

    /** 登录成功后销毁旧会话并重建新 Session（防会话固定），同时签发随机 CSRF 令牌。 */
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

    /** 核对请求头 X-CSRF-Token 与服务端 Session 令牌（使用常量时间比对防时序攻击）。 */
    public void checkCsrf() {
        String expected = token();
        String actual = request.getHeader("X-CSRF-Token");
        require(expected != null && actual != null && MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8), actual.getBytes(StandardCharsets.UTF_8)),
                403, "请求令牌无效，请重新登录");
    }

    /** 退出登录时销毁当前会话。 */
    public void end() {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }
}
