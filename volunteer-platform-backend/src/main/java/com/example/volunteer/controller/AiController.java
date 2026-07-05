package com.example.volunteer.controller;

import com.example.volunteer.common.Result;
import com.example.volunteer.service.AiService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/ai")
public class AiController {
    private final AiService aiService;

    /**
     * 方法说明：`AiController` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `aiService` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    public AiController(AiService aiService) {
        this.aiService = aiService;
    }

    /**
     * 方法说明：`registerChat` 用于处理用户账号、登录认证或会话相关业务。
     * 输入：参数 `body` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @PostMapping("/register-chat")
    public Result<Map<String, Object>> registerChat(@RequestBody Map<String, Object> body) {
        return Result.ok(aiService.registerChat(body));
    }

    /**
     * 方法说明：`activityPolish` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `body` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @PostMapping("/activity-polish")
    public Result<Map<String, Object>> activityPolish(@RequestBody Map<String, Object> body) {
        return Result.ok(aiService.activityPolish(body));
    }

    /**
     * 方法说明：`activityGuideChat` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `body` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @PostMapping("/activity-guide-chat")
    public Result<Map<String, Object>> activityGuideChat(@RequestBody Map<String, Object> body) {
        return Result.ok(aiService.activityGuideChat(body));
    }

    /**
     * 方法说明：`recommendActivities` 用于完成当前类中的核心业务处理逻辑。
     * 输入：无显式参数，主要从当前服务状态、上下文或系统环境读取数据。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/recommend-activities")
    public Result<Object> recommendActivities() {
        return Result.ok(aiService.recommendActivities());
    }
}
