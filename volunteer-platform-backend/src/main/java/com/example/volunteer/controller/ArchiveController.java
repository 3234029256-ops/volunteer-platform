package com.example.volunteer.controller;

import com.example.volunteer.common.Result;
import com.example.volunteer.service.ArchiveService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/archive")
public class ArchiveController {
    private final ArchiveService archiveService;

    /**
     * 方法说明：`ArchiveController` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `archiveService` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    public ArchiveController(ArchiveService archiveService) {
        this.archiveService = archiveService;
    }

    /**
     * 方法说明：`overview` 用于完成当前类中的核心业务处理逻辑。
     * 输入：无显式参数，主要从当前服务状态、上下文或系统环境读取数据。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() { return Result.ok(archiveService.overview()); }

    @GetMapping("/heatmap")
    public Result<List<Map<String, Object>>> heatmap(@RequestParam(required = false) Integer year) { return Result.ok(archiveService.heatmap(year)); }

    /**
     * 方法说明：`timeDistribution` 用于完成当前类中的核心业务处理逻辑。
     * 输入：无显式参数，主要从当前服务状态、上下文或系统环境读取数据。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/time-distribution")
    public Result<List<Map<String, Object>>> timeDistribution() { return Result.ok(archiveService.timeDistribution()); }

    /**
     * 方法说明：`typeRadar` 用于完成当前类中的核心业务处理逻辑。
     * 输入：无显式参数，主要从当前服务状态、上下文或系统环境读取数据。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/type-radar")
    public Result<List<Map<String, Object>>> typeRadar() { return Result.ok(archiveService.typeRadar()); }

    /**
     * 方法说明：`skillWordcloud` 用于完成当前类中的核心业务处理逻辑。
     * 输入：无显式参数，主要从当前服务状态、上下文或系统环境读取数据。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/skill-wordcloud")
    public Result<List<Map<String, Object>>> skillWordcloud() { return Result.ok(archiveService.skillWordcloud()); }

    /**
     * 方法说明：`impact` 用于完成当前类中的核心业务处理逻辑。
     * 输入：无显式参数，主要从当前服务状态、上下文或系统环境读取数据。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/impact")
    public Result<Map<String, Object>> impact() { return Result.ok(archiveService.impact()); }

    /**
     * 方法说明：`abilityGrowth` 用于完成当前类中的核心业务处理逻辑。
     * 输入：无显式参数，主要从当前服务状态、上下文或系统环境读取数据。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/ability-growth")
    public Result<List<Map<String, Object>>> abilityGrowth() { return Result.ok(archiveService.abilityGrowth()); }

    /**
     * 方法说明：`yearCompare` 用于完成当前类中的核心业务处理逻辑。
     * 输入：无显式参数，主要从当前服务状态、上下文或系统环境读取数据。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/year-compare")
    public Result<List<Map<String, Object>>> yearCompare() { return Result.ok(archiveService.yearCompare()); }

    /**
     * 方法说明：`rankPercentile` 用于完成当前类中的核心业务处理逻辑。
     * 输入：无显式参数，主要从当前服务状态、上下文或系统环境读取数据。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/rank-percentile")
    public Result<Map<String, Object>> rankPercentile() { return Result.ok(archiveService.rankPercentile()); }
}
