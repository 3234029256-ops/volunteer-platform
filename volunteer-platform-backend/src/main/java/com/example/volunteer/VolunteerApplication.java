package com.example.volunteer;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.example.volunteer.mapper")
public class VolunteerApplication {
    /**
     * 方法说明：`main` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `args` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    public static void main(String[] args) {
        SpringApplication.run(VolunteerApplication.class, args);
    }
}
