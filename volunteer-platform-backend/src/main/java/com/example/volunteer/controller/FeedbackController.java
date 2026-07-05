package com.example.volunteer.controller;

import com.example.volunteer.common.Result;
import com.example.volunteer.service.FeedbackService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/feedback")
public class FeedbackController {
    private final FeedbackService feedbackService;

    /**
     * 方法说明：`FeedbackController` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `feedbackService` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    /**
     * 方法说明：`add` 用于接收新增数据，校验后写入数据库。
     * 输入：参数 `body` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：无返回值时通过数据库变更、异常信息或统一响应对象体现处理结果。
     */
    @PostMapping("/add")
    public Result<Void> add(@RequestBody Map<String, Object> body) {
        feedbackService.add(body);
        return Result.ok();
    }

    /**
     * 方法说明：`list` 用于查询业务数据，并封装为前端需要的返回结构。
     * 输入：参数 `activityId` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/list/{activityId}")
    public Result<List<Map<String, Object>>> list(@PathVariable Long activityId) {
        return Result.ok(feedbackService.list(activityId));
    }
}
