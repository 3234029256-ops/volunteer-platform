package com.example.volunteer.controller;

import com.example.volunteer.common.Result;
import com.example.volunteer.service.UserService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/user")
public class UserController {
    private final UserService userService;

    /**
     * 方法说明：`UserController` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `userService` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    public UserController(UserService userService) {
        this.userService = userService;
    }

    /**
     * 方法说明：`login` 用于处理用户账号、登录认证或会话相关业务。
     * 输入：参数 `body` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, Object> body) {
        return Result.ok(userService.login(body));
    }

    /**
     * 方法说明：`register` 用于处理用户账号、登录认证或会话相关业务。
     * 输入：参数 `body` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @PostMapping("/register")
    public Result<Void> register(@RequestBody Map<String, Object> body) {
        userService.register(body);
        return Result.ok();
    }

    /**
     * 方法说明：`registerAi` 用于处理用户账号、登录认证或会话相关业务。
     * 输入：参数 `body` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @PostMapping("/register-ai")
    public Result<Void> registerAi(@RequestBody Map<String, Object> body) {
        body.put("register_mode", "ai_chat");
        userService.register(body);
        return Result.ok();
    }

    /**
     * 方法说明：`registerCheck` 用于处理用户账号、登录认证或会话相关业务。
     * 输入：参数 `field`、`value` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/register-check")
    public Result<Map<String, Object>> registerCheck(@RequestParam String field, @RequestParam String value) {
        return Result.ok(userService.registerCheck(field, value));
    }

    /**
     * 方法说明：`info` 用于完成当前类中的核心业务处理逻辑。
     * 输入：无显式参数，主要从当前服务状态、上下文或系统环境读取数据。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/info")
    public Result<Map<String, Object>> info() {
        return Result.ok(userService.info());
    }

    /**
     * 方法说明：`update` 用于根据输入参数更新业务数据或补全对象字段。
     * 输入：参数 `body` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：无返回值时通过数据库变更、异常信息或统一响应对象体现处理结果。
     */
    @PutMapping("/update")
    public Result<Void> update(@RequestBody Map<String, Object> body) {
        userService.update(body);
        return Result.ok();
    }

    /**
     * 方法说明：`list` 用于查询业务数据，并封装为前端需要的返回结构。
     * 输入：参数 `params` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/list")
    public Result<Object> list(@RequestParam Map<String, Object> params) {
        return Result.ok(userService.list(params));
    }

    /**
     * 方法说明：`updateStatus` 用于根据输入参数更新业务数据或补全对象字段。
     * 输入：参数 `id`、`body` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：无返回值时通过数据库变更、异常信息或统一响应对象体现处理结果。
     */
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Object status = body.get("status");
        userService.updateUserStatus(id, status == null ? null : Integer.parseInt(String.valueOf(status)));
        return Result.ok();
    }
}
