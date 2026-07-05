package com.example.volunteer.config;

import com.example.volunteer.common.BizException;
import com.example.volunteer.common.Result;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import javax.validation.ConstraintViolationException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    /**
     * 方法说明：`handleBiz` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `e` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @ExceptionHandler(BizException.class)
    public Result<Void> handleBiz(BizException e) {
        return Result.fail(e.getMessage());
    }

    /**
     * 方法说明：`handleValid` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `e` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class, ConstraintViolationException.class})
    public Result<Void> handleValid(Exception e) {
        return Result.fail("参数校验失败：" + e.getMessage());
    }

    /**
     * 方法说明：`handleUnauthorized` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `e` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @ExceptionHandler(UnauthorizedException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public Result<Void> handleUnauthorized(UnauthorizedException e) {
        return new Result<>(401, e.getMessage(), null);
    }

    /**
     * 方法说明：`handleOther` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `e` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleOther(Exception e) {
        return Result.fail(e.getMessage());
    }
}
