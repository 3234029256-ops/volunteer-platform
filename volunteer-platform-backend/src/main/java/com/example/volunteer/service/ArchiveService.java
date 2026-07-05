package com.example.volunteer.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.volunteer.config.LoginUser;
import com.example.volunteer.config.UserContext;
import com.example.volunteer.entity.Activity;
import com.example.volunteer.entity.Attendance;
import com.example.volunteer.mapper.ActivityMapper;
import com.example.volunteer.mapper.AttendanceMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 志愿服务档案服务
 * 为志愿者提供个人服务档案的可视化数据，包括总览统计、热力图、时间分布、分类雷达图、技能词云等。
 */
@Service
public class ArchiveService {
    private final AttendanceMapper attendanceMapper;
    private final ActivityMapper activityMapper;

    /**
     * 构造函数，注入签到和活动 Mapper。
     */
    public ArchiveService(AttendanceMapper attendanceMapper, ActivityMapper activityMapper) {
        this.attendanceMapper = attendanceMapper;
        this.activityMapper = activityMapper;
    }

    /**
     * 个人志愿服务总览：总时长、活动数、服务天数、预估受益人数、排名百分位。
     * @return Map 包含 totalHours、activityCount、serviceDays、beneficiaries、rankPercentile
     */
    public Map<String, Object> overview() {
        List<Attendance> list = myConfirmed();
        BigDecimal total = list.stream().map(Attendance::getServiceHours).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("totalHours", total);
        data.put("activityCount", list.stream().map(Attendance::getActivityId).filter(Objects::nonNull).distinct().count());
        data.put("serviceDays", list.stream().map(a -> a.getCheckoutTime() == null ? null : a.getCheckoutTime().toLocalDate()).filter(Objects::nonNull).distinct().count());
        data.put("beneficiaries", list.size() * 25);
        data.put("rankPercentile", Math.min(99, 50 + total.intValue()));
        return data;
    }

    /**
     * 年度服务时长热力图数据，按日期汇总每日服务时长。
     * @param year 年份，null 则默认当前年份
     * @return 列表，每项含 date 和 hours
     */
    public List<Map<String, Object>> heatmap(Integer year) {
        int y = year == null ? LocalDate.now().getYear() : year;
        Map<LocalDate, BigDecimal> grouped = new TreeMap<>();
        for (Attendance a : myConfirmed()) {
            LocalDate date = a.getCheckoutTime() == null ? null : a.getCheckoutTime().toLocalDate();
            if (date != null && date.getYear() == y) {
                grouped.put(date, grouped.getOrDefault(date, BigDecimal.ZERO).add(a.getServiceHours() == null ? BigDecimal.ZERO : a.getServiceHours()));
            }
        }
        return grouped.entrySet().stream().map(e -> pair("date", e.getKey().toString(), "hours", e.getValue())).collect(Collectors.toList());
    }

    /**
     * 服务时间分布：工作日/周末/晚间三个维度的服务时长。
     * 周六日→周末，18:00后→晚间，其余→工作日。
     * @return 列表，每项含 name 和 value
     */
    public List<Map<String, Object>> timeDistribution() {
        Map<String, BigDecimal> grouped = new LinkedHashMap<>();
        grouped.put("工作日", BigDecimal.ZERO);
        grouped.put("周末", BigDecimal.ZERO);
        grouped.put("晚间", BigDecimal.ZERO);
        for (Attendance a : myConfirmed()) {
            Activity activity = activityMapper.selectById(a.getActivityId());
            String key = "工作日";
            if (activity != null && activity.getStartTime() != null) {
                DayOfWeek day = activity.getStartTime().getDayOfWeek();
                if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY) key = "周末";
                if (activity.getStartTime().getHour() >= 18) key = "晚间";
            }
            grouped.put(key, grouped.getOrDefault(key, BigDecimal.ZERO).add(a.getServiceHours() == null ? BigDecimal.ZERO : a.getServiceHours()));
        }
        return grouped.entrySet().stream().map(e -> pair("name", e.getKey(), "value", e.getValue())).collect(Collectors.toList());
    }

    /**
     * 活动分类雷达图数据，按活动类型ID分组汇总服务时长。
     * @return 列表，每项含 type 和 hours
     */
    public List<Map<String, Object>> typeRadar() {
        Map<Long, BigDecimal> grouped = new LinkedHashMap<>();
        for (Attendance a : myConfirmed()) {
            Activity activity = activityMapper.selectById(a.getActivityId());
            Long typeId = activity == null ? 0L : activity.getTypeId();
            grouped.put(typeId, grouped.getOrDefault(typeId, BigDecimal.ZERO).add(a.getServiceHours() == null ? BigDecimal.ZERO : a.getServiceHours()));
        }
        return grouped.entrySet().stream().map(e -> pair("type", "类型" + e.getKey(), "hours", e.getValue())).collect(Collectors.toList());
    }

    /**
     * 技能词云数据，基于参与活动数量模拟生成。
     * @return 列表，每项含 name 和 value
     */
    public List<Map<String, Object>> skillWordcloud() {
        String[] skills = {"沟通表达", "组织协作", "环保实践", "公益宣传", "秩序维护", "文化讲解", "耐心陪伴"};
        List<Map<String, Object>> result = new ArrayList<>();
        int base = Math.max(1, myConfirmed().size());
        for (int i = 0; i < skills.length; i++) result.add(pair("name", skills[i], "value", base * (skills.length - i)));
        return result;
    }

    /**
     * 个人影响力展示：预估受益人数 + 最近6条服务时间线。
     * @return Map 包含 beneficiaries 和 timeline
     */
    public Map<String, Object> impact() {
        List<Map<String, Object>> timeline = myConfirmed().stream().limit(6).map(a -> {
            Activity activity = activityMapper.selectById(a.getActivityId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("title", activity == null ? "志愿服务" : activity.getTitle());
            m.put("time", a.getCheckoutTime());
            m.put("description", "完成 " + (a.getServiceHours() == null ? BigDecimal.ZERO : a.getServiceHours()) + " 小时服务");
            return m;
        }).collect(Collectors.toList());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("beneficiaries", myConfirmed().size() * 25);
        data.put("timeline", timeline);
        return data;
    }

    /**
     * 能力成长雷达图数据，基于参与活动数量模拟计算各维度得分。
     * 维度：沟通、协作、执行、策划、应变。
     * @return 列表，每项含 name 和 score（上限100）
     */
    public List<Map<String, Object>> abilityGrowth() {
        String[] abilities = {"沟通", "协作", "执行", "策划", "应变"};
        List<Map<String, Object>> result = new ArrayList<>();
        int count = myConfirmed().size();
        for (int i = 0; i < abilities.length; i++) result.add(pair("name", abilities[i], "score", Math.min(100, 50 + count * 8 + i * 4)));
        return result;
    }

    /**
     * 年度服务时长对比，按年份分组汇总。
     * @return 列表，每项含 year 和 hours
     */
    public List<Map<String, Object>> yearCompare() {
        Map<Integer, BigDecimal> grouped = new TreeMap<>();
        for (Attendance a : myConfirmed()) {
            if (a.getCheckoutTime() == null) continue;
            int year = a.getCheckoutTime().getYear();
            grouped.put(year, grouped.getOrDefault(year, BigDecimal.ZERO).add(a.getServiceHours() == null ? BigDecimal.ZERO : a.getServiceHours()));
        }
        return grouped.entrySet().stream().map(e -> pair("year", e.getKey(), "hours", e.getValue())).collect(Collectors.toList());
    }

    /**
     * 排名百分位，复用 overview 数据。
     */
    public Map<String, Object> rankPercentile() {
        return overview();
    }

    /**
     * 获取当前登录用户所有已确认的签到记录，按签退时间降序排列。
     */
    private List<Attendance> myConfirmed() {
        LoginUser login = UserContext.require();
        return attendanceMapper.selectList(new LambdaQueryWrapper<Attendance>()
                .eq(Attendance::getStudentId, login.getId())
                .eq(Attendance::getConfirmStatus, "confirmed")
                .orderByDesc(Attendance::getCheckoutTime));
    }

    /**
     * 快速构建键值对 Map，用于前端图表数据格式。
     */
    private Map<String, Object> pair(String k1, Object v1, String k2, Object v2) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put(k1, v1);
        m.put(k2, v2);
        return m;
    }
}
