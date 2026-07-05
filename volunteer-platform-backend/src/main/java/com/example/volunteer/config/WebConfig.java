package com.example.volunteer.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final JwtUtil jwtUtil;

    @Value("${app.cors-origin:http://localhost:5173}")
    private String corsOrigin;

    /**
     * 方法说明：`WebConfig` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `jwtUtil` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    public WebConfig(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    /**
     * 方法说明：`addCorsMappings` 用于接收新增数据，校验后写入数据库。
     * 输入：参数 `registry` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：无返回值时通过数据库变更、异常信息或统一响应对象体现处理结果。
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins(corsOrigin)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }

    /**
     * 方法说明：`addInterceptors` 用于接收新增数据，校验后写入数据库。
     * 输入：参数 `registry` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：无返回值时通过数据库变更、异常信息或统一响应对象体现处理结果。
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            /**
             * 方法说明：`preHandle` 用于完成当前类中的核心业务处理逻辑。
             * 输入：参数 `request`、`response`、`handler` 由控制器请求、服务层调用或内部工具方法传入。
             * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
             * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
             */
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
                    return true;
                }
                String header = request.getHeader("Authorization");
                if (header != null && header.startsWith("Bearer ")) {
                    UserContext.set(jwtUtil.parse(header.substring(7)));
                }
                return true;
            }

            /**
             * 方法说明：`afterCompletion` 用于完成当前类中的核心业务处理逻辑。
             * 输入：参数 `request`、`response`、`handler`、`ex` 由控制器请求、服务层调用或内部工具方法传入。
             * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
             * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
             */
            @Override
            public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
                UserContext.clear();
            }
        }).addPathPatterns("/**");
    }
}
