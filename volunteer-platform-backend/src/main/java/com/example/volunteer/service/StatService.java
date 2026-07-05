package com.example.volunteer.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.volunteer.config.UserContext;
import com.example.volunteer.entity.Activity;
import com.example.volunteer.entity.ActivityType;
import com.example.volunteer.entity.Attendance;
import com.example.volunteer.entity.User;
import com.example.volunteer.mapper.ActivityMapper;
import com.example.volunteer.mapper.ActivityTypeMapper;
import com.example.volunteer.mapper.AttendanceMapper;
import com.example.volunteer.mapper.SignupMapper;
import com.example.volunteer.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 数据统计服务
 * 为管理员和组织者提供平台级/个人级数据统计，包括概览、学院服务时长、活动分类分布、月度趋势等。
 */
@Service
public class StatService {
    private final UserMapper userMapper;
    private final ActivityMapper activityMapper;
    private final ActivityTypeMapper activityTypeMapper;
    private final SignupMapper signupMapper;
    private final AttendanceMapper attendanceMapper;

    /**
     * 构造函数，注入五个数据访问层组件。
     */
    public StatService(UserMapper userMapper, ActivityMapper activityMapper, ActivityTypeMapper activityTypeMapper, SignupMapper signupMapper, AttendanceMapper attendanceMapper) {
        this.userMapper = userMapper;
        this.activityMapper = activityMapper;
        this.activityTypeMapper = activityTypeMapper;
        this.signupMapper = signupMapper;
        this.attendanceMapper = attendanceMapper;
    }

    /**
     * 平台总览统计：用户总数、活动总数、报名总数、总服务时长。
     * @return Map 包含 user_count、activity_count、signup_count、total_hours
     */
    public Map<String, Object> overview() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("user_count", userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getDeleted, 0)));
        data.put("activity_count", activityMapper.selectCount(new LambdaQueryWrapper<Activity>().eq(Activity::getDeleted, 0)));
        data.put("signup_count", signupMapper.selectCount(null));
        data.put("total_hours", confirmed().stream().map(Attendance::getServiceHours).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
        return data;
    }

    /**
     * 组织者个人统计：我的活动数、系统总报名数、待确认签到数。
     * @return Map 包含 activity_count、signup_count、pending_attendance
     */
    public Map<String, Object> organizer() {
        Long id = UserContext.require().getId();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("activity_count", activityMapper.selectCount(new LambdaQueryWrapper<Activity>().eq(Activity::getOrganizerId, id).eq(Activity::getDeleted, 0)));
        data.put("signup_count", signupMapper.selectCount(null));
        data.put("pending_attendance", attendanceMapper.selectCount(new LambdaQueryWrapper<Attendance>().eq(Attendance::getConfirmStatus, "pending")));
        return data;
    }

    /**
     * 各学院服务时长统计，按学院分组汇总已确认签到记录的服务时长。
     * @return 列表，每项含 college 和 hours
     */
    public List<Map<String, Object>> collegeHours() {
        Map<String, BigDecimal> grouped = new LinkedHashMap<>();
        for (Attendance a : confirmed()) {
            User u = userMapper.selectById(a.getStudentId());
            String college = u == null || !StringUtils.hasText(u.getCollege()) ? "未知学院" : u.getCollege();
            grouped.put(college, grouped.getOrDefault(college, BigDecimal.ZERO).add(a.getServiceHours() == null ? BigDecimal.ZERO : a.getServiceHours()));
        }
        return grouped.entrySet().stream().map(e -> pair("college", e.getKey(), "hours", e.getValue())).collect(Collectors.toList());
    }

    /**
     * 活动分类数量分布统计，按活动 type_id 分组计数。
     * @return 列表，每项含 type_id、type_name、count
     */
    public List<Map<String, Object>> activityType() {
        Map<Long, String> typeNames = activityTypeMapper.selectList(null).stream()
                .collect(Collectors.toMap(ActivityType::getId, ActivityType::getTypeName, (left, right) -> left, LinkedHashMap::new));
        Map<Long, Long> grouped = activityMapper.selectList(new LambdaQueryWrapper<Activity>().eq(Activity::getDeleted, 0)).stream()
                .collect(Collectors.groupingBy(activity -> activity.getTypeId() == null ? 0L : activity.getTypeId(), LinkedHashMap::new, Collectors.counting()));
        return grouped.entrySet().stream().map(e -> {
            Map<String, Object> item = pair("type_id", e.getKey(), "count", e.getValue());
            item.put("type_name", typeNames.getOrDefault(e.getKey(), "未分类"));
            return item;
        }).collect(Collectors.toList());
    }

    /**
     * 月度服务时长趋势统计，按 yyyy-MM 分组汇总。
     * @return 列表，每项含 month 和 hours
     */
    public List<Map<String, Object>> monthly() {
        Map<String, BigDecimal> grouped = new TreeMap<>();
        for (Attendance a : confirmed()) {
            if (a.getCheckoutTime() == null) continue;
            String month = a.getCheckoutTime().toLocalDate().toString().substring(0, 7);
            grouped.put(month, grouped.getOrDefault(month, BigDecimal.ZERO).add(a.getServiceHours() == null ? BigDecimal.ZERO : a.getServiceHours()));
        }
        return grouped.entrySet().stream().map(e -> pair("month", e.getKey(), "hours", e.getValue())).collect(Collectors.toList());
    }

    /**
     * 查询所有确认状态为 confirmed 的签到记录。
     */
    private List<Attendance> confirmed() {
        return attendanceMapper.selectList(new LambdaQueryWrapper<Attendance>().eq(Attendance::getConfirmStatus, "confirmed"));
    }

    /**
     * 快速构建键值对 Map。
     */
    private Map<String, Object> pair(String k1, Object v1, String k2, Object v2) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put(k1, v1);
        m.put(k2, v2);
        return m;
    }
}
