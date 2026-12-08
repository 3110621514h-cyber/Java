package edu.lab.cms.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * SpringMVC Web 子容器配置类：开启注解 MVC、AspectJ 切面代理并映射前端静态资源与首页跳转。
 */
@Configuration
@EnableWebMvc
@EnableAspectJAutoProxy
@ComponentScan({"edu.lab.cms.web", "edu.lab.cms.aspect"})
public class MvcConfig implements WebMvcConfigurer {
    /** 放行前端 HTML/CSS/JS 静态资源目录。 */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/assets/**").addResourceLocations("/assets/");
    }

    /** 访问项目根路径时自动重定向到前端工作台首页。 */
    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addRedirectViewController("/", "/assets/index.html").setContextRelative(true);
    }
}
