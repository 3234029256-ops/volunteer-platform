package com.example.volunteer.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.volunteer.common.Roles;
import com.example.volunteer.entity.Activity;
import com.example.volunteer.entity.Attendance;
import com.example.volunteer.entity.User;
import com.example.volunteer.mapper.ActivityMapper;
import com.example.volunteer.mapper.AttendanceMapper;
import com.example.volunteer.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 排行榜服务
 * 提供志愿者服务时长排行榜和平台首页概览数据。
 * 仅统计已确认（confirmed）的签到记录。
 */
@Service
public class RankingService {
    private final ActivityMapper activityMapper;
    private final AttendanceMapper attendanceMapper;
    private final UserMapper userMapper;

    /**
     * 构造函数，注入活动、签到、用户三个 Mapper。
     * @param activityMapper   活动表 Mapper
     * @param attendanceMapper 签到表 Mapper
     * @param userMapper       用户表 Mapper
     */
    public RankingService(ActivityMapper activityMapper, AttendanceMapper attendanceMapper, UserMapper userMapper) {
        this.activityMapper = activityMapper;
        this.attendanceMapper = attendanceMapper;
        this.userMapper = userMapper;
    }

    /**
     * 平台首页概览数据，包含活动总数、参与人数、总服务时长。
     * @return Map 包含 activityCount、totalParticipants、totalServiceHours 等
     */
    public Map<String, Object> homeOverview() {
        Map<String, Object> data = new LinkedHashMap<>();
        Long studentCount = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getRole, Roles.STUDENT)
                .eq(User::getDeleted, 0));
        Long activityCount = activityMapper.selectCount(new LambdaQueryWrapper<Activity>()
                .eq(Activity::getDeleted, 0));
        data.put("activityCount", activityCount);
        data.put("totalActivities", activityCount);
        data.put("participantCount", studentCount);
        data.put("totalParticipants", studentCount);
        BigDecimal total = confirmed().stream()
                .map(Attendance::getServiceHours)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        data.put("totalServiceHours", total);
        data.put("totalHours", total);
        return data;
    }

    /**
     * 志愿者服务时长排行榜，按总服务时长降序、活动数量降序排列。
     * @param limit 返回前 N 名，至少返回 1 名
     * @return 排行榜列表（含匿名姓名、学院、总时长、活动数）
     */
    public List<Map<String, Object>> volunteerHours(int limit) {
        Map<Long, List<Attendance>> grouped = confirmed().stream()
                .filter(a -> a.getStudentId() != null)
                .collect(Collectors.groupingBy(Attendance::getStudentId));
        return grouped.entrySet().stream()
                .map(e -> rankingItem(e.getKey(), e.getValue()))
                .filter(Objects::nonNull)
                .sorted((a, b) -> {
                    BigDecimal h1 = (BigDecimal) a.get("totalHours");
                    BigDecimal h2 = (BigDecimal) b.get("totalHours");
                    int c = h2.compareTo(h1);
                    if (c != 0) return c;
                    Integer c1 = (Integer) a.get("activityCount");
                    Integer c2 = (Integer) b.get("activityCount");
                    return c2.compareTo(c1);
                })
                .limit(Math.max(1, limit))
                .collect(Collectors.toList());
    }

    /**
     * 组装排行榜单项数据，服务时长为0的不显示。
     * @param studentId 学生ID
     * @param records   该学生的所有已确认签到记录
     * @return 排行榜单项 Map，含 studentId、name（脱敏）、college、totalHours、activityCount
     */
    private Map<String, Object> rankingItem(Long studentId, List<Attendance> records) {
        User user = userMapper.selectById(studentId);
        if (user == null || !Roles.STUDENT.equals(user.getRole())) return null;
        BigDecimal hours = records.stream()
                .map(Attendance::getServiceHours)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (hours.compareTo(BigDecimal.ZERO) <= 0) return null;
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("studentId", studentId);
        item.put("name", maskName(user.getRealName()));
        item.put("realName", user.getRealName());
        item.put("college", StringUtils.hasText(user.getCollege()) ? user.getCollege() : "未知学院");
        item.put("totalHours", hours);
        item.put("activityCount", (int) records.stream().map(Attendance::getActivityId).filter(Objects::nonNull).distinct().count());
        return item;
    }

    /**
     * 查询所有确认状态为 confirmed 的签到记录。
     * @return 已确认签到记录列表
     */
    private List<Attendance> confirmed() {
        return attendanceMapper.selectList(new LambdaQueryWrapper<Attendance>().eq(Attendance::getConfirmStatus, "confirmed"));
    }

    /**
     * 姓名脱敏处理：1字→"X*"，2字→"X*"，3字及以上→"X**"。
     * @param name 原始姓名
     * @return 脱敏后的姓名
     */
    private String maskName(String name) {
        if (!StringUtils.hasText(name)) return "匿名志愿者";
        if (name.length() <= 1) return name + "*";
        if (name.length() == 2) return name.substring(0, 1) + "*";
        return name.substring(0, 1) + "**";
    }
}
