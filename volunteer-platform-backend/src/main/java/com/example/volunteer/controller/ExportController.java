package com.example.volunteer.controller;

import com.example.volunteer.service.ExportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/export")
public class ExportController {
    private final ExportService exportService;

    /**
     * 方法说明：`ExportController` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `exportService` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    public ExportController(ExportService exportService) {
        this.exportService = exportService;
    }

    /**
     * 方法说明：`exportVolunteerRecords` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `body` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @PostMapping("/volunteer-records")
    public ResponseEntity<byte[]> exportVolunteerRecords(@RequestBody Map<String, Object> body) throws Exception {
        ExportService.ExportFile file = exportService.exportVolunteerRecords(body);
        String encoded = URLEncoder.encode(file.getFileName(), StandardCharsets.UTF_8.name()).replace("+", "%20");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded)
                .contentType(MediaType.parseMediaType(file.getContentType()))
                .body(file.getBytes());
    }
}
