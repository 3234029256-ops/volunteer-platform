package com.example.volunteer.controller;

import com.example.volunteer.common.Result;
import com.example.volunteer.entity.Notice;
import com.example.volunteer.service.NoticeService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/notice")
public class NoticeController {
    private final NoticeService noticeService;

    /**
     * 方法说明：`NoticeController` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `noticeService` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    public NoticeController(NoticeService noticeService) {
        this.noticeService = noticeService;
    }

    /**
     * 方法说明：`list` 用于查询业务数据，并封装为前端需要的返回结构。
     * 输入：参数 `params` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @GetMapping("/list")
    public Result<Object> list(@RequestParam Map<String, Object> params) {
        return Result.ok(noticeService.list(params));
    }

    /**
     * 方法说明：`add` 用于接收新增数据，校验后写入数据库。
     * 输入：参数 `body` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：无返回值时通过数据库变更、异常信息或统一响应对象体现处理结果。
     */
    @PostMapping("/add")
    public Result<Void> add(@RequestBody Map<String, Object> body) {
        noticeService.add(body);
        return Result.ok();
    }

    /**
     * 方法说明：`update` 用于根据输入参数更新业务数据或补全对象字段。
     * 输入：参数 `body` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：无返回值时通过数据库变更、异常信息或统一响应对象体现处理结果。
     */
    @PutMapping("/update")
    public Result<Void> update(@RequestBody Map<String, Object> body) {
        noticeService.update(body);
        return Result.ok();
    }

    /**
     * 方法说明：`delete` 用于根据编号或条件删除、软删除或移除业务数据。
     * 输入：参数 `id` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：无返回值时通过数据库变更、异常信息或统一响应对象体现处理结果。
     */
    @DeleteMapping("/delete/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        noticeService.delete(id);
        return Result.ok();
    }
}
