package com.example.volunteer.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.volunteer.common.Roles;
import com.example.volunteer.config.LoginUser;
import com.example.volunteer.config.UserContext;
import com.example.volunteer.entity.Activity;
import com.example.volunteer.entity.Attendance;
import com.example.volunteer.entity.Signup;
import com.example.volunteer.entity.User;
import com.example.volunteer.mapper.ActivityMapper;
import com.example.volunteer.mapper.AttendanceMapper;
import com.example.volunteer.mapper.SignupMapper;
import com.example.volunteer.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 数据导出服务
 * 提供志愿服务记录的多格式导出（CSV/HTML），支持按角色过滤数据权限。
 * CSV 格式兼容 Excel 打开（带 UTF-8 BOM），HTML 格式可用于打印 PDF。
 */
@Service
public class ExportService {
    private final SignupMapper signupMapper;
    private final ActivityMapper activityMapper;
    private final AttendanceMapper attendanceMapper;
    private final UserMapper userMapper;

    /**
     * 构造函数，注入四个数据访问层组件。
     */
    public ExportService(SignupMapper signupMapper, ActivityMapper activityMapper, AttendanceMapper attendanceMapper, UserMapper userMapper) {
        this.signupMapper = signupMapper;
        this.activityMapper = activityMapper;
        this.attendanceMapper = attendanceMapper;
        this.userMapper = userMapper;
    }

    /**
     * 导出志愿服务记录，支持 CSV（默认）和 HTML/PDF 两种格式。
     * @param body 筛选条件（activityId、college、activityTypeId、startDate、endDate）和导出格式（format）
     * @return ExportFile 包含文件名、ContentType 和字节数组
     */
    public ExportFile exportVolunteerRecords(Map<String, Object> body) {
        LoginUser login = UserContext.require();
        String format = String.valueOf(body.getOrDefault("format", "excel"));
        List<RecordRow> rows = queryRows(login, body);
        String fileName = "志愿服务记录_" + LocalDate.now() + ("pdf".equalsIgnoreCase(format) ? ".html" : ".csv");
        if ("pdf".equalsIgnoreCase(format)) {
            return new ExportFile(fileName, "text/html;charset=UTF-8", html(rows).getBytes(StandardCharsets.UTF_8));
        }
        byte[] bytes = ("﻿" + csv(rows)).getBytes(StandardCharsets.UTF_8);
        return new ExportFile(fileName, "text/csv;charset=UTF-8", bytes);
    }

    /**
     * 根据筛选条件和用户角色查询导出数据行。
     * 管理员可看全部，组织者只看自己的活动，学生只看自己的记录。
     */
    private List<RecordRow> queryRows(LoginUser login, Map<String, Object> body) {
        Long activityId = num(body.get("activityId"));
        String college = str(body.get("college"));
        Long activityTypeId = num(body.get("activityTypeId"));
        LocalDateTime start = parseDate(str(body.get("startDate")), true);
        LocalDateTime end = parseDate(str(body.get("endDate")), false);
        return signupMapper.selectList(new LambdaQueryWrapper<Signup>().orderByDesc(Signup::getCreateTime)).stream()
                .map(s -> toRow(s))
                .filter(Objects::nonNull)
                .filter(r -> allowRole(login, r))
                .filter(r -> activityId == null || Objects.equals(activityId, r.activityId))
                .filter(r -> !StringUtils.hasText(college) || college.equals(r.college))
                .filter(r -> activityTypeId == null || Objects.equals(activityTypeId, r.activityTypeId))
                .filter(r -> start == null || (r.activityStart != null && !r.activityStart.isBefore(start)))
                .filter(r -> end == null || (r.activityStart != null && !r.activityStart.isAfter(end)))
                .collect(Collectors.toList());
    }

    /**
     * 按角色过滤数据权限：管理员看全部，组织者看自己的活动，学生看自己的记录。
     */
    private boolean allowRole(LoginUser login, RecordRow row) {
        if (Roles.ADMIN.equals(login.getRole())) return true;
        if (Roles.ORGANIZER.equals(login.getRole())) return Objects.equals(login.getId(), row.organizerId);
        return Objects.equals(login.getId(), row.studentId);
    }

    /**
     * 将报名记录连同活动、学生、签到信息组装为导出行对象。
     * @param signup 报名记录
     * @return 导出行对象，关键数据缺失时返回 null
     */
    private RecordRow toRow(Signup signup) {
        Activity activity = activityMapper.selectById(signup.getActivityId());
        User student = userMapper.selectById(signup.getStudentId());
        if (activity == null || student == null) return null;
        Attendance attendance = attendanceMapper.selectOne(new LambdaQueryWrapper<Attendance>()
                .eq(Attendance::getActivityId, signup.getActivityId())
                .eq(Attendance::getStudentId, signup.getStudentId())
                .last("limit 1"));
        User organizer = activity.getOrganizerId() == null ? null : userMapper.selectById(activity.getOrganizerId());
        RecordRow row = new RecordRow();
        row.activityId = activity.getId();
        row.activityTypeId = activity.getTypeId();
        row.organizerId = activity.getOrganizerId();
        row.studentId = student.getId();
        row.activityTitle = activity.getTitle();
        row.studentName = student.getRealName();
        row.studentNo = student.getUsername();
        row.college = student.getCollege();
        row.location = activity.getLocation();
        row.activityStart = activity.getStartTime();
        row.activityEnd = activity.getEndTime();
        row.signupTime = signup.getCreateTime();
        row.auditStatus = signup.getAuditStatus();
        row.checkinTime = attendance == null ? null : attendance.getCheckinTime();
        row.checkoutTime = attendance == null ? null : attendance.getCheckoutTime();
        row.serviceHours = attendance == null ? BigDecimal.ZERO : attendance.getServiceHours();
        row.confirmStatus = attendance == null ? "-" : attendance.getConfirmStatus();
        row.organizerName = organizer == null ? "-" : organizer.getRealName();
        return row;
    }

    /**
     * 生成 CSV 格式内容（逗号分隔，字段用双引号包裹）。
     */
    private String csv(List<RecordRow> rows) {
        StringBuilder sb = new StringBuilder("活动名称,学生姓名,学号,学院,活动地点,开始时间,结束时间,报名时间,审核状态,签到时间,签退时间,服务时长,确认状态,负责人\n");
        for (RecordRow r : rows) {
            sb.append(String.join(",", Arrays.asList(esc(r.activityTitle), esc(r.studentName), esc(r.studentNo), esc(r.college), esc(r.location), esc(r.activityStart), esc(r.activityEnd), esc(r.signupTime), esc(r.auditStatus), esc(r.checkinTime), esc(r.checkoutTime), esc(r.serviceHours), esc(r.confirmStatus), esc(r.organizerName)))).append('\n');
        }
        return sb.toString();
    }

    /**
     * 生成 HTML 格式内容（带样式表格，可用于打印 PDF）。
     */
    private String html(List<RecordRow> rows) {
        StringBuilder sb = new StringBuilder("<!doctype html><html><head><meta charset='UTF-8'><title>志愿服务记录</title><style>body{font-family:Arial,'Microsoft YaHei',sans-serif;padding:24px}table{border-collapse:collapse;width:100%;font-size:12px}th,td{border:1px solid #ddd;padding:6px}th{background:#f3f4f6}</style></head><body><h2>高校志愿者服务平台志愿服务记录</h2><p>导出时间：" + LocalDateTime.now() + "</p><table><thead><tr><th>活动</th><th>学生</th><th>学号</th><th>学院</th><th>地点</th><th>开始</th><th>结束</th><th>服务时长</th><th>状态</th></tr></thead><tbody>");
        for (RecordRow r : rows) {
            sb.append("<tr><td>").append(safe(r.activityTitle)).append("</td><td>").append(safe(r.studentName)).append("</td><td>").append(safe(r.studentNo)).append("</td><td>").append(safe(r.college)).append("</td><td>").append(safe(r.location)).append("</td><td>").append(safe(r.activityStart)).append("</td><td>").append(safe(r.activityEnd)).append("</td><td>").append(safe(r.serviceHours)).append("</td><td>").append(safe(r.confirmStatus)).append("</td></tr>");
        }
        return sb.append("</tbody></table></body></html>").toString();
    }

    /** CSV 字段转义：双引号包裹，内部双引号转义 */
    private String esc(Object value) {
        String text = value == null ? "" : String.valueOf(value);
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    /** HTML 安全转义：& < > */
    private String safe(Object value) {
        return String.valueOf(value == null ? "" : value).replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** 安全转换为字符串 */
    private String str(Object v) { return v == null ? "" : String.valueOf(v); }
    /** 安全转换为 Long，无效返回 null */
    private Long num(Object v) { return v == null || !StringUtils.hasText(String.valueOf(v)) ? null : Long.parseLong(String.valueOf(v)); }
    /** 日期字符串解析为 LocalDateTime，10位日期补全起止时分秒 */
    private LocalDateTime parseDate(String text, boolean start) {
        if (!StringUtils.hasText(text)) return null;
        if (text.length() <= 10) return LocalDate.parse(text).atTime(start ? 0 : 23, start ? 0 : 59, start ? 0 : 59);
        return LocalDateTime.parse(text.replace(" ", "T"));
    }

    /** 导出行数据结构（内部类，16个字段） */
    private static class RecordRow {
        Long activityId;
        Long activityTypeId;
        Long organizerId;
        Long studentId;
        String activityTitle;
        String studentName;
        String studentNo;
        String college;
        String location;
        LocalDateTime activityStart;
        LocalDateTime activityEnd;
        LocalDateTime signupTime;
        String auditStatus;
        LocalDateTime checkinTime;
        LocalDateTime checkoutTime;
        BigDecimal serviceHours;
        String confirmStatus;
        String organizerName;
    }

    /** 导出文件封装（文件名 + ContentType + 字节数组） */
    public static class ExportFile {
        private final String fileName;
        private final String contentType;
        private final byte[] bytes;

        /** 构造函数，初始化文件名、内容类型和字节数据 */
        public ExportFile(String fileName, String contentType, byte[] bytes) {
            this.fileName = fileName;
            this.contentType = contentType;
            this.bytes = bytes;
        }

        /** 获取文件名（含扩展名） */
        public String getFileName() { return fileName; }
        /** 获取 HTTP Content-Type 头 */
        public String getContentType() { return contentType; }
        /** 获取文件二进制内容 */
        public byte[] getBytes() { return bytes; }
    }
}
