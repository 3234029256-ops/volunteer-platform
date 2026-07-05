package com.example.volunteer.controller;

import com.example.volunteer.common.Result;
import com.example.volunteer.service.SignupService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/signup")
public class SignupController {
    private final SignupService signupService;

    /**
     * 方法说明：`SignupController` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `signupService` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    public SignupController(SignupService signupService) {
        this.signupService = signupService;
    }

    /**
     * 方法说明：`add` 用于接收新增数据，校验后写入数据库。
     * 输入：参数 `body` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：无返回值时通过数据库变更、异常信息或统一响应对象体现处理结果。
     */
    @PostMapping("/add")
    public Result<Void> add(@RequestBody Map<String, Object> body) {
        signupService.add(body);
        return Result.ok();
    }

    /**
     * 方法说明：`cancel` 用于校验权限、登录状态或业务条件是否满足。
     * 输入：参数 `body` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回判断结果或在校验失败时抛出业务异常。
     */
    @PutMapping("/cancel")
    public Result<Void> cancel(@RequestBody Map<String, Object> body) {
        signupService.cancel(body);
        return Result.ok();
    }

    /**
     * 方法说明：`my` 用于完成当前类中的核心业务处理逻辑。
     * 输入：无显式参数，主要从当前服务状态、上下文或系统环境读取数据。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/my")
    public Result<List<Map<String, Object>>> my() {
        return Result.ok(signupService.my());
    }

    /**
     * 方法说明：`audit` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `body` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @PutMapping("/audit")
    public Result<Void> audit(@RequestBody Map<String, Object> body) {
        signupService.audit(body);
        return Result.ok();
    }

    /**
     * 查询所有审核通过的报名记录（成功报名的学生）。
     * 管理员可查看全部，组织者仅可查看自己发布活动的报名记录。
     * 返回数据中每条记录包含学生信息和 activity_title（参加的活动名称）。
     * @return 审核通过的报名记录列表
     */
    @GetMapping("/all-approved")
    public Result<List<Map<String, Object>>> allApproved() {
        return Result.ok(signupService.listAllApproved());
    }

    /**
     * 方法说明：`list` 用于查询业务数据，并封装为前端需要的返回结构。
     * 输入：参数 `activityId` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/list/{activityId}")
    public Result<List<Map<String, Object>>> list(@PathVariable Long activityId) {
        return Result.ok(signupService.listByActivity(activityId));
    }
}
