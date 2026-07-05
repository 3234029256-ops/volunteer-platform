package com.example.volunteer.controller;

import com.example.volunteer.common.Result;
import com.example.volunteer.service.AttendanceService;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/attendance")
public class AttendanceController {
    private final AttendanceService attendanceService;

    /**
     * 方法说明：`AttendanceController` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `attendanceService` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    /**
     * 方法说明：`checkin` 用于校验权限、登录状态或业务条件是否满足。
     * 输入：参数 `body` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回判断结果或在校验失败时抛出业务异常。
     */
    @PostMapping("/checkin")
    public Result<Void> checkin(@RequestBody Map<String, Object> body) {
        attendanceService.checkin(body);
        return Result.ok();
    }

    /**
     * 方法说明：`checkout` 用于校验权限、登录状态或业务条件是否满足。
     * 输入：参数 `body` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回判断结果或在校验失败时抛出业务异常。
     */
    @PostMapping("/checkout")
    public Result<Void> checkout(@RequestBody Map<String, Object> body) {
        attendanceService.checkout(body);
        return Result.ok();
    }

    /**
     * 查询所有活动的签到记录（成功报名的学生），管理员可查看全部，组织者仅可查看自己活动的记录。
     * 返回数据中包含 activity_title 字段，表示学生参加的活动名称。
     * @return 签到记录列表（含活动名称、学生信息）
     */
    @GetMapping("/all")
    public Result<List<Map<String, Object>>> all() {
        return Result.ok(attendanceService.listAll());
    }

    /**
     * 方法说明：`list` 用于查询业务数据，并封装为前端需要的返回结构。
     * 输入：参数 `activityId` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/list/{activityId}")
    public Result<List<Map<String, Object>>> list(@PathVariable Long activityId) {
        return Result.ok(attendanceService.listByActivity(activityId));
    }

    /**
     * 方法说明：`myActivityStatus` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `activityId` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/my/activity/{activityId}/status")
    public Result<Map<String, Object>> myActivityStatus(@PathVariable Long activityId) {
        return Result.ok(attendanceService.myActivityStatus(activityId));
    }

    /**
     * 方法说明：`myRecords` 用于完成当前类中的核心业务处理逻辑。
     * 输入：无显式参数，主要从当前服务状态、上下文或系统环境读取数据。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/my/records")
    public Result<List<Map<String, Object>>> myRecords() {
        return Result.ok(attendanceService.myRecords());
    }

    /**
     * 方法说明：`records` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `activityId` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/activity/{activityId}/records")
    public Result<List<Map<String, Object>>> records(@PathVariable Long activityId) {
        return Result.ok(attendanceService.listByActivity(activityId));
    }

    /**
     * 方法说明：`volunteers` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `activityId` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/activity/{activityId}/volunteers")
    public Result<List<Map<String, Object>>> volunteers(@PathVariable Long activityId) {
        return Result.ok(attendanceService.volunteers(activityId));
    }

    /**
     * 方法说明：`activityStatistics` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `activityId` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/statistics/activity/{activityId}")
    public Result<Map<String, Object>> activityStatistics(@PathVariable Long activityId) {
        return Result.ok(attendanceService.activityStatistics(activityId));
    }

    /**
     * 方法说明：`export` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `activityId`、`response` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/activity/{activityId}/export")
    public void export(@PathVariable Long activityId, HttpServletResponse response) throws IOException {
        attendanceService.export(activityId, response);
    }

    /**
     * 方法说明：`confirm` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `body` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @PutMapping("/confirm")
    public Result<Void> confirm(@RequestBody Map<String, Object> body) {
        attendanceService.confirm(body);
        return Result.ok();
    }
}
