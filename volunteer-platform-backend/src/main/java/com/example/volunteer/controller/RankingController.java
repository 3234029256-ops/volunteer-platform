package com.example.volunteer.controller;

import com.example.volunteer.common.Result;
import com.example.volunteer.service.RankingService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/ranking")
public class RankingController {
    private final RankingService rankingService;

    /**
     * 方法说明：`RankingController` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `rankingService` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    public RankingController(RankingService rankingService) {
        this.rankingService = rankingService;
    }

    /**
     * 方法说明：`homeOverview` 用于完成当前类中的核心业务处理逻辑。
     * 输入：无显式参数，主要从当前服务状态、上下文或系统环境读取数据。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/home-overview")
    public Result<Map<String, Object>> homeOverview() {
        return Result.ok(rankingService.homeOverview());
    }

    @GetMapping("/volunteer-hours")
    public Result<List<Map<String, Object>>> volunteerHours(@RequestParam(defaultValue = "10") Integer limit) {
        return Result.ok(rankingService.volunteerHours(limit == null ? 10 : limit));
    }
}
