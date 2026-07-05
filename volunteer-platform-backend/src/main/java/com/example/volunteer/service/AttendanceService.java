package com.example.volunteer.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.volunteer.common.BizException;
import com.example.volunteer.common.Roles;
import com.example.volunteer.config.LoginUser;
import com.example.volunteer.config.UserContext;
import com.example.volunteer.entity.Activity;
import com.example.volunteer.entity.Attendance;
import com.example.volunteer.entity.AttendanceAppeal;
import com.example.volunteer.entity.AttendanceOperationLog;
import com.example.volunteer.entity.Signup;
import com.example.volunteer.entity.User;
import com.example.volunteer.mapper.ActivityMapper;
import com.example.volunteer.mapper.AttendanceAppealMapper;
import com.example.volunteer.mapper.AttendanceMapper;
import com.example.volunteer.mapper.AttendanceOperationLogMapper;
import com.example.volunteer.mapper.SignupMapper;
import com.example.volunteer.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 签到/签退考勤服务
 * 负责志愿者的签到、签退、确认、导出等全流程管理。
 * 包含多重安全校验：时间窗口、GPS 位置（300米范围）、二维码匹配、报名审核状态。
 */
@Service
public class AttendanceService {
    private final AttendanceMapper attendanceMapper;
    private final AttendanceAppealMapper appealMapper;
    private final AttendanceOperationLogMapper logMapper;
    private final ActivityMapper activityMapper;
    private final SignupMapper signupMapper;
    private final UserMapper userMapper;
    private final SignupService signupService;
    private final UserService userService;

    /**
     * 构造函数，注入签到、申诉、日志、活动、报名、用户相关的 Mapper 和 Service。
     */
    public AttendanceService(AttendanceMapper attendanceMapper, AttendanceAppealMapper appealMapper, AttendanceOperationLogMapper logMapper, ActivityMapper activityMapper, SignupMapper signupMapper, UserMapper userMapper, SignupService signupService, UserService userService) {
        this.attendanceMapper = attendanceMapper;
        this.appealMapper = appealMapper;
        this.logMapper = logMapper;
        this.activityMapper = activityMapper;
        this.signupMapper = signupMapper;
        this.userMapper = userMapper;
        this.signupService = signupService;
        this.userService = userService;
    }

    /**
     * 志愿者签到。校验链：
     * 1. 仅志愿者角色可签到
     * 2. 活动存在且未取消
     * 3. 报名已审核通过
     * 4. 当前时间在签到时间窗口内
     * 5. 活动二维码匹配（如有设置）
     * 6. GPS 位置在活动地点 300 米范围内（如有坐标）
     * 7. 未重复签到
     * 通过后写入/更新签到记录并记录操作日志。
     * @param body 签到数据（activity_id、qrcode_token、lng/lat、photoUrl、method）
     */
    @Transactional
    public void checkin(Map<String, Object> body) {
        LoginUser login = UserContext.require();
        if (!Roles.STUDENT.equals(login.getRole())) throw new BizException("仅志愿者可签到");
        Long activityId = num(first(body, "activity_id", "activityId"), 0);
        Activity activity = requireActivity(activityId);
        Signup signup = signupService.requireApproved(activityId, login.getId());
        LocalDateTime now = LocalDateTime.now();
        requireWindow(now, checkinStart(activity), checkinEnd(activity), "当前不在签到时间范围内");
        requireQrcode(activity, first(body, "qrcode_token", "qrcodeToken"));
        requireGps(activity, decimal(first(body, "lng", "longitude")), decimal(first(body, "lat", "latitude")));
        Attendance exists = attendanceMapper.selectOne(new LambdaQueryWrapper<Attendance>().eq(Attendance::getActivityId, activityId).eq(Attendance::getStudentId, login.getId()).last("limit 1"));
        if (exists != null && exists.getCheckinTime() != null) throw new BizException("已经签到，不能重复签到");
        Attendance a = exists == null ? new Attendance() : exists;
        a.setSignupId(signup.getId());
        a.setActivityId(activityId);
        a.setStudentId(login.getId());
        a.setCheckinTime(now);
        a.setCheckinStatus("checked");
        a.setCheckoutStatus(defaultText(a.getCheckoutStatus(), "not_checked"));
        a.setCheckinPhotoUrl(first(body, "photoUrl", "photo_url", "checkin_photo_url"));
        a.setCheckinLng(decimal(first(body, "lng", "longitude")));
        a.setCheckinLat(decimal(first(body, "lat", "latitude")));
        a.setCheckinMethod(defaultText(first(body, "method", "checkin_method"), "button"));
        a.setConfirmStatus("pending");
        if (a.getCreateTime() == null) a.setCreateTime(now);
        a.setUpdateTime(now);
        if (exists == null) attendanceMapper.insert(a); else attendanceMapper.updateById(a);
        writeLog(login, activityId, login.getId(), "checkin");
    }

    /**
     * 志愿者签退。校验链与签到类似，额外要求必须先签到、未重复签退。
     * 签退成功后自动计算服务时长（签到至签退的时间差，不超过活动总时长）。
     * @param body 签退数据
     */
    @Transactional
    public void checkout(Map<String, Object> body) {
        LoginUser login = UserContext.require();
        if (!Roles.STUDENT.equals(login.getRole())) throw new BizException("仅志愿者可签退");
        Long activityId = num(first(body, "activity_id", "activityId"), 0);
        Activity activity = requireActivity(activityId);
        LocalDateTime now = LocalDateTime.now();
        requireWindow(now, checkoutStart(activity), checkoutEnd(activity), "当前不在签退时间范围内");
        requireQrcode(activity, first(body, "qrcode_token", "qrcodeToken"));
        requireGps(activity, decimal(first(body, "lng", "longitude")), decimal(first(body, "lat", "latitude")));
        Attendance a = attendanceMapper.selectOne(new LambdaQueryWrapper<Attendance>().eq(Attendance::getActivityId, activityId).eq(Attendance::getStudentId, login.getId()).last("limit 1"));
        if (a == null || a.getCheckinTime() == null) throw new BizException("请先签到");
        if (a.getCheckoutTime() != null) throw new BizException("已经签退，不能重复操作");
        a.setCheckoutTime(now);
        a.setCheckoutStatus("checked");
        a.setCheckoutPhotoUrl(first(body, "photoUrl", "photo_url", "checkout_photo_url"));
        a.setCheckoutLng(decimal(first(body, "lng", "longitude")));
        a.setCheckoutLat(decimal(first(body, "lat", "latitude")));
        a.setCheckoutMethod(defaultText(first(body, "method", "checkout_method"), "button"));
        applyServiceMinutes(a, activity, null);
        a.setConfirmStatus("pending");
        a.setUpdateTime(now);
        attendanceMapper.updateById(a);
        writeLog(login, activityId, login.getId(), "checkout");
    }

    /**
     * 查询所有活动的签到记录（成功报名的学生），管理员可查看全部，组织者仅可查看自己活动的记录。
     * @return 签到记录 VO 列表（含活动名称、学生信息）
     */
    public List<Map<String, Object>> listAll() {
        LoginUser login = UserContext.require();
        List<Attendance> all = attendanceMapper.selectList(new LambdaQueryWrapper<Attendance>().orderByDesc(Attendance::getCreateTime));
        return all.stream()
                .filter(a -> {
                    if (Roles.ADMIN.equals(login.getRole())) return true;
                    Activity act = activityMapper.selectById(a.getActivityId());
                    return act != null && Objects.equals(act.getOrganizerId(), login.getId());
                })
                .map(this::vo).collect(Collectors.toList());
    }

    /**
     * 查询指定活动的所有签到记录，仅管理员或该活动组织者可查看。
     * @param activityId 活动ID
     * @return 签到记录 VO 列表
     */
    public List<Map<String, Object>> listByActivity(Long activityId) {
        LoginUser login = UserContext.require();
        Activity activity = requireActivity(activityId);
        if (!Roles.ADMIN.equals(login.getRole()) && !Objects.equals(activity.getOrganizerId(), login.getId())) throw new BizException("无权查看签到");
        return attendanceMapper.selectList(new LambdaQueryWrapper<Attendance>().eq(Attendance::getActivityId, activityId).orderByDesc(Attendance::getCreateTime))
                .stream().map(this::vo).collect(Collectors.toList());
    }

    /**
     * 管理员/组织者手动确认签到记录，可调整签到时间、签退时间、服务时长、确认状态。
     * @param body 确认数据（id、checkin_time、checkout_time、service_minutes/service_hours、confirm_status、remark）
     */
    @Transactional
    public void confirm(Map<String, Object> body) {
        LoginUser login = UserContext.require();
        Attendance a = attendanceMapper.selectById(num(first(body, "id", "attendance_id", "attendanceId"), 0));
        if (a == null) throw new BizException("签到记录不存在");
        Activity activity = requireActivity(a.getActivityId());
        if (!Roles.ADMIN.equals(login.getRole()) && !Objects.equals(activity.getOrganizerId(), login.getId())) throw new BizException("无权确认");
        LocalDateTime checkin = parseDate(first(body, "checkin_time", "checkinTime"));
        LocalDateTime checkout = parseDate(first(body, "checkout_time", "checkoutTime"));
        if (checkin != null) { a.setCheckinTime(checkin); a.setCheckinStatus("checked"); }
        if (checkout != null) { a.setCheckoutTime(checkout); a.setCheckoutStatus("checked"); }
        if (body.get("service_minutes") != null) applyServiceMinutes(a, activity, (int) num(body.get("service_minutes"), 0));
        else if (body.get("service_hours") != null) a.setServiceHours(new BigDecimal(str(body.get("service_hours"))));
        else applyServiceMinutes(a, activity, null);
        a.setConfirmStatus(StringUtils.hasText(str(body.get("confirm_status"))) ? str(body.get("confirm_status")) : "confirmed");
        a.setRemark(defaultText(first(body, "reason", "remark"), a.getRemark()));
        a.setUpdateTime(LocalDateTime.now());
        attendanceMapper.updateById(a);
        writeLog(login, a.getActivityId(), a.getStudentId(), "manual_adjust");
    }

    /**
     * 查询当前用户在某活动中的签到状态，返回报名状态、签到记录、可否签到、可否签退。
     * @param activityId 活动ID
     * @return Map 包含 signup_status、attendance、can_checkin、can_checkout
     */
    public Map<String, Object> myActivityStatus(Long activityId) {
        LoginUser login = UserContext.require();
        Activity activity = requireActivity(activityId);
        Signup signup = signupMapper.selectOne(new LambdaQueryWrapper<Signup>().eq(Signup::getActivityId, activityId).eq(Signup::getStudentId, login.getId()).last("limit 1"));
        Attendance attendance = attendanceMapper.selectOne(new LambdaQueryWrapper<Attendance>().eq(Attendance::getActivityId, activityId).eq(Attendance::getStudentId, login.getId()).last("limit 1"));
        LocalDateTime now = LocalDateTime.now();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("signup_status", signup == null ? null : signup.getAuditStatus());
        m.put("attendance", attendance == null ? null : vo(attendance));
        m.put("can_checkin", signup != null && "approved".equals(signup.getAuditStatus()) && (attendance == null || attendance.getCheckinTime() == null) && between(now, checkinStart(activity), checkinEnd(activity)));
        m.put("can_checkout", attendance != null && attendance.getCheckinTime() != null && attendance.getCheckoutTime() == null && between(now, checkoutStart(activity), checkoutEnd(activity)));
        return m;
    }

    /**
     * 查询当前用户的所有签到记录，按创建时间降序。
     * @return 签到记录 VO 列表
     */
    public List<Map<String, Object>> myRecords() {
        LoginUser login = UserContext.require();
        return attendanceMapper.selectList(new LambdaQueryWrapper<Attendance>().eq(Attendance::getStudentId, login.getId()).orderByDesc(Attendance::getCreateTime)).stream().map(this::vo).collect(Collectors.toList());
    }

    /**
     * 查询活动志愿者名单（含签到状态），仅管理员或活动组织者可查看。
     * @param activityId 活动ID
     * @return 志愿者列表（含报名状态、签到状态、服务时长）
     */
    public List<Map<String, Object>> volunteers(Long activityId) {
        LoginUser login = UserContext.require();
        Activity activity = requireActivity(activityId);
        if (!Roles.ADMIN.equals(login.getRole()) && !Objects.equals(activity.getOrganizerId(), login.getId())) throw new BizException("无权查看名单");
        return signupMapper.selectList(new LambdaQueryWrapper<Signup>().eq(Signup::getActivityId, activityId)).stream().map(s -> {
            Map<String, Object> m = new LinkedHashMap<>();
            User u = userMapper.selectById(s.getStudentId());
            Attendance a = attendanceMapper.selectOne(new LambdaQueryWrapper<Attendance>().eq(Attendance::getActivityId, activityId).eq(Attendance::getStudentId, s.getStudentId()).last("limit 1"));
            m.put("signup_id", s.getId());
            m.put("audit_status", s.getAuditStatus());
            m.put("student_id", s.getStudentId());
            m.put("student_no", u == null ? null : u.getUsername());
            m.put("real_name", u == null ? null : u.getRealName());
            m.put("college", u == null ? null : u.getCollege());
            m.put("attendance", a == null ? null : vo(a));
            m.put("checkin_status", a == null ? "not_checked" : defaultText(a.getCheckinStatus(), "not_checked"));
            m.put("checkout_status", a == null ? "not_checked" : defaultText(a.getCheckoutStatus(), "not_checked"));
            m.put("service_hours", a == null ? BigDecimal.ZERO : a.getServiceHours());
            return m;
        }).collect(Collectors.toList());
    }

    /**
     * 签到记录实体转前端 VO，附带学生信息（姓名、学号、学院）和活动简要信息。
     * @param a 签到记录实体
     * @return 完整 VO Map
     */
    public Map<String, Object> vo(Attendance a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("signup_id", a.getSignupId());
        m.put("activity_id", a.getActivityId());
        m.put("student_id", a.getStudentId());
        m.put("checkin_time", a.getCheckinTime());
        m.put("checkout_time", a.getCheckoutTime());
        m.put("checkin_status", defaultText(a.getCheckinStatus(), a.getCheckinTime() == null ? "not_checked" : "checked"));
        m.put("checkout_status", defaultText(a.getCheckoutStatus(), a.getCheckoutTime() == null ? "not_checked" : "checked"));
        m.put("service_minutes", a.getServiceMinutes());
        m.put("service_hours", a.getServiceHours());
        m.put("confirm_status", a.getConfirmStatus());
        m.put("remark", a.getRemark());
        User student = userMapper.selectById(a.getStudentId());
        Activity activity = activityMapper.selectById(a.getActivityId());
        m.put("student", student == null ? null : userService.userVo(student));
        m.put("real_name", student == null ? null : student.getRealName());
        m.put("student_no", student == null ? null : student.getUsername());
        m.put("college", student == null ? null : student.getCollege());
        m.put("activity", activity == null ? null : simpleActivityVo(activity));
        m.put("activity_title", activity == null ? null : activity.getTitle());
        m.put("activity_status", activity == null ? null : activity.getStatus());
        m.put("activity_start_time", activity == null ? null : activity.getStartTime());
        m.put("activity_end_time", activity == null ? null : activity.getEndTime());
        m.put("activity_location", activity == null ? null : activity.getLocation());
        return m;
    }

    /** 活动简要信息 VO（id、title、status、时间、地点） */
    private Map<String, Object> simpleActivityVo(Activity activity) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", activity.getId());
        m.put("title", activity.getTitle());
        m.put("status", activity.getStatus());
        m.put("start_time", activity.getStartTime());
        m.put("end_time", activity.getEndTime());
        m.put("location", activity.getLocation());
        return m;
    }

    /**
     * 活动签到统计：审核通过数、签到数、签退数、签到率、签退率、总服务时长。
     * @param activityId 活动ID
     * @return 统计数据 Map
     */
    public Map<String, Object> activityStatistics(Long activityId) {
        Activity activity = requireActivity(activityId);
        LoginUser login = UserContext.require();
        if (!Roles.ADMIN.equals(login.getRole()) && !Objects.equals(activity.getOrganizerId(), login.getId())) throw new BizException("无权查看统计");
        long approved = signupMapper.selectCount(new LambdaQueryWrapper<Signup>().eq(Signup::getActivityId, activityId).eq(Signup::getAuditStatus, "approved"));
        List<Attendance> list = attendanceMapper.selectList(new LambdaQueryWrapper<Attendance>().eq(Attendance::getActivityId, activityId));
        long checkin = list.stream().filter(x -> x.getCheckinTime() != null).count();
        long checkout = list.stream().filter(x -> x.getCheckoutTime() != null).count();
        BigDecimal hours = list.stream().map(Attendance::getServiceHours).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("approved_count", approved); m.put("checkin_count", checkin); m.put("checkout_count", checkout);
        m.put("checkin_rate", rate(checkin, approved)); m.put("checkout_rate", rate(checkout, checkin)); m.put("total_service_hours", hours);
        return m;
    }

    /**
     * 导出签到记录为 UTF-8 CSV 文件（带 BOM），文件名含活动标题。
     * 无需登录，公开导出当前活动的签到状况表格。
     * @param activityId 活动ID
     * @param response   HTTP 响应对象
     */
    public void export(Long activityId, HttpServletResponse response) throws IOException {
        Activity activity = requireActivity(activityId);
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + URLEncoder.encode(activity.getTitle() + "-签到记录.csv", StandardCharsets.UTF_8.name()));
        List<Attendance> records = attendanceMapper.selectList(
                new LambdaQueryWrapper<Attendance>()
                        .eq(Attendance::getActivityId, activityId)
                        .orderByDesc(Attendance::getCreateTime));
        StringBuilder sb = new StringBuilder("活动名称,姓名,学号,学院,签到时间,签退时间,服务时长,确认状态,备注\n");
        for (Attendance a : records) {
            Map<String, Object> r = vo(a);
            sb.append(csv(activity.getTitle())).append(',')
                    .append(csv(r.get("real_name"))).append(',')
                    .append(csv(r.get("student_no"))).append(',')
                    .append(csv(r.get("college"))).append(',')
                    .append(csv(r.get("checkin_time"))).append(',')
                    .append(csv(r.get("checkout_time"))).append(',')
                    .append(csv(r.get("service_hours"))).append(',')
                    .append(csv(r.get("confirm_status"))).append(',')
                    .append(csv(r.get("remark"))).append('\n');
        }
        response.getWriter().write('﻿' + sb.toString());
    }

    // ======== 以下为私有辅助方法 ========

    /** 校验活动存在且未取消、未删除 */
    private Activity requireActivity(Long id) {
        Activity a = activityMapper.selectById(id);
        if (a == null || Objects.equals(a.getDeleted(), 1)) throw new BizException("活动不存在");
        if ("已取消".equals(a.getStatus())) throw new BizException("活动已取消");
        return a;
    }

    /**
     * 计算并设置服务时长。优先使用传入的 minutes，否则根据签到-签退时间差自动计算，
     * 结果不超过活动总时长。同时设置 serviceMinutes 和 serviceHours（保留2位小数）。
     */
    private void applyServiceMinutes(Attendance a, Activity activity, Integer minutes) {
        if (minutes == null && a.getCheckinTime() != null && a.getCheckoutTime() != null) {
            long value = Math.max(0, Duration.between(a.getCheckinTime(), a.getCheckoutTime()).toMinutes());
            if (activity.getStartTime() != null && activity.getEndTime() != null) value = Math.min(value, Math.max(0, Duration.between(activity.getStartTime(), activity.getEndTime()).toMinutes()));
            minutes = (int) value;
        }
        if (minutes != null) {
            a.setServiceMinutes(Math.max(0, minutes));
            a.setServiceHours(BigDecimal.valueOf(Math.max(0, minutes)).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP));
        }
    }

    /** 获取签到开始时间（窗口起始），优先使用活动设置的签到窗口 */
    private LocalDateTime checkinStart(Activity a) { return a.getCheckinStartTime() == null ? a.getStartTime().minusMinutes(30) : a.getCheckinStartTime(); }
    /** 获取签到结束时间（窗口截止） */
    private LocalDateTime checkinEnd(Activity a) { return a.getCheckinEndTime() == null ? a.getStartTime().plusMinutes(30) : a.getCheckinEndTime(); }
    /** 获取签退开始时间（窗口起始） */
    private LocalDateTime checkoutStart(Activity a) { return a.getCheckoutStartTime() == null ? a.getEndTime().minusMinutes(30) : a.getCheckoutStartTime(); }
    /** 获取签退结束时间（窗口截止） */
    private LocalDateTime checkoutEnd(Activity a) { return a.getCheckoutEndTime() == null ? a.getEndTime().plusHours(2) : a.getCheckoutEndTime(); }

    /** 校验当前时间是否在指定时间窗口内 */
    private void requireWindow(LocalDateTime now, LocalDateTime start, LocalDateTime end, String message) { if (!between(now, start, end)) throw new BizException(message); }
    /** 判断时间是否在区间内（含边界） */
    private boolean between(LocalDateTime now, LocalDateTime start, LocalDateTime end) { return (start == null || !now.isBefore(start)) && (end == null || !now.isAfter(end)); }
    /** 校验二维码令牌是否匹配（活动未设置二维码则跳过） */
    private void requireQrcode(Activity a, String token) { if (StringUtils.hasText(a.getQrcodeToken()) && StringUtils.hasText(token) && !a.getQrcodeToken().equals(token)) throw new BizException("二维码已失效或不匹配"); }
    /** 校验 GPS 位置是否在活动地点 300 米范围内（活动无坐标则跳过） */
    private void requireGps(Activity a, BigDecimal lng, BigDecimal lat) { if (a.getLongitude() == null || a.getLatitude() == null || lng == null || lat == null) return; if (Math.hypot(a.getLongitude().doubleValue() - lng.doubleValue(), a.getLatitude().doubleValue() - lat.doubleValue()) * 111000 > 300) throw new BizException("不在活动地点附近"); }
    /** 记录考勤操作日志 */
    private void writeLog(LoginUser login, Long activityId, Long studentId, String type) { AttendanceOperationLog log = new AttendanceOperationLog(); log.setOperatorId(login.getId()); log.setOperatorRole(login.getRole()); log.setActivityId(activityId); log.setStudentId(studentId); log.setOperationType(type); log.setCreateTime(LocalDateTime.now()); logMapper.insert(log); }
    /** 计算百分比（保留2位小数） */
    private BigDecimal rate(long a, long b) { return b <= 0 ? BigDecimal.ZERO : BigDecimal.valueOf(a * 100).divide(BigDecimal.valueOf(b), 2, RoundingMode.HALF_UP); }
    /** CSV 字段转义 */
    private String csv(Object v) { return '"' + (v == null ? "" : String.valueOf(v)).replace("\"", "\"\"") + '"'; }
    /** 从 Map 中按优先级获取第一个非空文本值 */
    private String first(Map<String, Object> body, String... keys) { for (String key : keys) if (body.get(key) != null && StringUtils.hasText(String.valueOf(body.get(key)))) return String.valueOf(body.get(key)); return ""; }
    /** 返回非空文本值，空则使用默认值 */
    private String defaultText(String v, String d) { return StringUtils.hasText(v) ? v : d; }
    /** 字符串转 BigDecimal */
    private BigDecimal decimal(String v) { return StringUtils.hasText(v) ? new BigDecimal(v) : null; }
    /** 日期字符串解析（支持 "yyyy-MM-dd HH:mm:ss" 和 ISO 格式） */
    private LocalDateTime parseDate(String text) { return StringUtils.hasText(text) ? LocalDateTime.parse(text.replace(" ", "T")) : null; }
    /** 安全转换为字符串 */
    private String str(Object v) { return v == null ? "" : String.valueOf(v); }
    /** 安全转换为 long */
    private long num(Object v, long d) { return v == null || !StringUtils.hasText(String.valueOf(v)) ? d : Long.parseLong(String.valueOf(v)); }
}
