package com.example.volunteer.controller;

import com.example.volunteer.common.Result;
import com.example.volunteer.service.MapService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/map")
public class MapController {
    private final MapService mapService;

    /**
     * 方法说明：`MapController` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `mapService` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    public MapController(MapService mapService) {
        this.mapService = mapService;
    }

    /**
     * 方法说明：`geocode` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `body` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @PostMapping("/geocode")
    public Result<Map<String, Object>> geocode(@RequestBody Map<String, Object> body) {
        return Result.ok(mapService.geocode(text(body, "address"), text(body, "city")));
    }

    /**
     * 方法说明：`routePlan` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `body` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @PostMapping("/route-plan")
    public Result<Map<String, Object>> routePlan(@RequestBody Map<String, Object> body) {
        return Result.ok(mapService.routePlan(body));
    }

    /**
     * 方法说明：`activity` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `activityId` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/activity/{activityId}")
    public Result<Map<String, Object>> activity(@PathVariable Long activityId) {
        return Result.ok(mapService.activityLocation(activityId));
    }

    /**
     * 方法说明：`myActivityLocations` 用于完成当前类中的核心业务处理逻辑。
     * 输入：无显式参数，主要从当前服务状态、上下文或系统环境读取数据。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/my-activity-locations")
    public Result<List<Map<String, Object>>> myActivityLocations() {
        return Result.ok(mapService.myActivityLocations());
    }

    /**
     * 方法说明：`recruitingActivityLocations` 用于完成当前类中的核心业务处理逻辑。
     * 输入：无显式参数，主要从当前服务状态、上下文或系统环境读取数据。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/recruiting-activity-locations")
    public Result<List<Map<String, Object>>> recruitingActivityLocations() {
        return Result.ok(mapService.recruitingActivityLocations());
    }

    @GetMapping("/activity-points")
    public Result<List<Map<String, Object>>> activityPoints(@RequestParam(required = false) String scope) {
        return Result.ok("recruiting".equals(scope) ? mapService.recruitingActivityLocations() : mapService.myActivityLocations());
    }

    /**
     * 方法说明：`routeOrigin` 用于完成当前类中的核心业务处理逻辑。
     * 输入：无显式参数，主要从当前服务状态、上下文或系统环境读取数据。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/route-origin")
    public Result<Map<String, Object>> routeOrigin() {
        return Result.ok(mapService.routeOrigin());
    }

    /**
     * 方法说明：`text` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `body`、`key` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    private static String text(Map<String, Object> body, String key) {
        Object value = body == null ? null : body.get(key);
        return value == null ? null : String.valueOf(value);
    }
}
