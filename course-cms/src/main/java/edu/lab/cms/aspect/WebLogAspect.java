package edu.lab.cms.aspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 请求日志切面：记录进入的 Controller 方法、耗时与异常类型。
 * 注意：切面目标（Controller）位于 SpringMVC 子容器，
 * 因此本切面必须由子容器扫描并由子容器的 @EnableAspectJAutoProxy 织入，
 * 放在根容器中不会生效——这是父子容器划分的经典考点。
 */
@Aspect
@Component
public class WebLogAspect {

    private static final Logger log = LoggerFactory.getLogger(WebLogAspect.class);

    @Pointcut("execution(* edu.lab.cms.web..*(..)) && @within(org.springframework.web.bind.annotation.RestController)")
    public void pt() {
    }

    @Around("pt()")
    public Object around(ProceedingJoinPoint pjp) throws Throwable {
        long start = System.nanoTime();
        String method = pjp.getSignature().toShortString();
        log.info("[REQ] {}", method);
        try {
            Object result = pjp.proceed();
            log.info("[RESP] {} 耗时：{}ms", method,
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start));
            return result;
        } catch (Throwable t) {
            log.warn("[ERR] {} 异常类型：{}", method, t.getClass().getSimpleName());
            throw t;
        }
    }
}
