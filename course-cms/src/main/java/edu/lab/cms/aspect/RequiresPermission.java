package edu.lab.cms.aspect;

import java.lang.annotation.*;

/**
 * 接口权限声明注解，配合 PermissionAspect 在控制器方法执行前完成鉴权。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RequiresPermission {
    /** 所需 RBAC 权限编码（如 article:edit、article:review）。 */
    String value();
    /** 是否为写操作：为 true 时强制校验请求头 X-CSRF-Token。 */
    boolean write() default false;
}
