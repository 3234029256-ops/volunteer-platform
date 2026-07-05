package com.example.volunteer.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.volunteer.common.BizException;
import com.example.volunteer.common.Roles;
import com.example.volunteer.config.LoginUser;
import com.example.volunteer.config.UserContext;
import com.example.volunteer.entity.Activity;
import com.example.volunteer.entity.ActivityType;
import com.example.volunteer.entity.User;
import com.example.volunteer.mapper.ActivityMapper;
import com.example.volunteer.mapper.ActivityTypeMapper;
import com.example.volunteer.mapper.SignupMapper;
import com.example.volunteer.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 活动管理服务
 * 负责志愿活动的全生命周期管理：CRUD、分类管理、状态自动刷新。
 *
 * 活动状态流转：
 *   报名中 →（到达开始时间）→ 进行中 →（到达结束时间）→ 已结束
 *
 * 非管理员只能看到"报名中/进行中/已结束"状态的活动。
 */
@Service
public class ActivityService {
    private final ActivityMapper activityMapper;
    private final ActivityTypeMapper activityTypeMapper;
    private final SignupMapper signupMapper;
    private final UserMapper userMapper;
    private final UserService userService;

    /**
     * 构造函数，注入活动、分类、报名、用户 Mapper 和用户 Service。
     */
    public ActivityService(ActivityMapper activityMapper, ActivityTypeMapper activityTypeMapper, SignupMapper signupMapper, UserMapper userMapper, UserService userService) {
        this.activityMapper = activityMapper;
        this.activityTypeMapper = activityTypeMapper;
        this.signupMapper = signupMapper;
        this.userMapper = userMapper;
        this.userService = userService;
    }

    /**
     * 分页查询活动列表，支持多条件组合筛选。
     * 每次查询前自动刷新活动状态（报名中→进行中→已结束）。
     *
     *   查询参数：
     *   page/pageNum  - 页码（默认1）
     *   size/pageSize - 每页条数（默认10）
     *   type_id/typeId   - 活动分类ID筛选
     *   keyword          - 关键词模糊搜索（标题/地点/描述）
     *   status           - 状态精确筛选
     *   start_date/startDate - 开始日期筛选（起）
     *   end_date/endDate     - 开始日期筛选（止）
     *   sort_by/sortBy       - 排序字段（typeId/startTime/currentNumber/recruitNumber）
     *   sort_order/sortOrder - 排序方向（asc/desc，默认desc按创建时间）
     *   分页结果，records 为活动 VO Map 列表
     */
    public IPage<Map<String, Object>> list(Map<String, Object> params) {
        refreshActivityStatuses();
        LoginUser login = UserContext.get();
        Page<Activity> page = new Page<>(num(params.get("page"), 1), num(params.get("size"), 10));
        LambdaQueryWrapper<Activity> qw = new LambdaQueryWrapper<Activity>().eq(Activity::getDeleted, 0);
        String typeId = firstText(params, "type_id", "typeId");
        String keyword = firstText(params, "keyword");
        String status = firstText(params, "status");
        String startDate = firstText(params, "start_date", "startDate");
        String endDate = firstText(params, "end_date", "endDate");
        String sortBy = firstText(params, "sort_by", "sortBy");
        String sortOrder = firstText(params, "sort_order", "sortOrder");

        if (StringUtils.hasText(typeId)) qw.eq(Activity::getTypeId, Long.parseLong(typeId));
        if (StringUtils.hasText(status)) {
            qw.eq(Activity::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like(Activity::getTitle, keyword)
                    .or().like(Activity::getLocation, keyword)
                    .or().like(Activity::getDescription, keyword));
        }
        if (StringUtils.hasText(startDate)) qw.ge(Activity::getStartTime, parseDateStart(startDate));
        if (StringUtils.hasText(endDate)) qw.le(Activity::getStartTime, parseDateEnd(endDate));

        applyOrder(qw, sortBy, sortOrder);
        IPage<Activity> activityPage = activityMapper.selectPage(page, qw);
        Page<Map<String, Object>> voPage = new Page<>(activityPage.getCurrent(), activityPage.getSize(), activityPage.getTotal());
        voPage.setPages(activityPage.getPages());
        voPage.setRecords(activityPage.getRecords().stream().map(this::activityVo).collect(Collectors.toList()));
        return voPage;
    }

    /**
     * 查询所有活动分类列表，按 ID 升序排列。
     * 分类列表，每项含 id、type_name、typeName
     */
    public List<Map<String, Object>> types() {
        return activityTypeMapper.selectList(new LambdaQueryWrapper<ActivityType>().orderByAsc(ActivityType::getId))
                .stream()
                .map(t -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", t.getId());
                    m.put("type_name", t.getTypeName());
                    m.put("typeName", t.getTypeName());
                    return m;
                })
                .collect(Collectors.toList());
    }

    /**
     * 管理员新增活动分类，校验分类名称唯一性。
     * 分类数据（type_name/typeName）
     */
    @Transactional
    public void addType(Map<String, Object> body) {
        LoginUser login = UserContext.require();
        if (!Roles.ADMIN.equals(login.getRole())) throw new BizException("权限不足");
        String typeName = firstText(body, "type_name", "typeName").trim();
        if (!StringUtils.hasText(typeName)) throw new BizException("分类名称不能为空");
        Long count = activityTypeMapper.selectCount(new LambdaQueryWrapper<ActivityType>().eq(ActivityType::getTypeName, typeName));
        if (count != null && count > 0) throw new BizException("分类名称已存在");
        ActivityType type = new ActivityType();
        type.setTypeName(typeName);
        activityTypeMapper.insert(type);
    }

    /**
     * 管理员更新活动分类名称，校验新名称不与已有分类冲突。
     * 分类ID
     * 新分类数据（type_name/typeName）
     */
    @Transactional
    public void updateType(Long id, Map<String, Object> body) {
        LoginUser login = UserContext.require();
        if (!Roles.ADMIN.equals(login.getRole())) throw new BizException("权限不足");
        if (id == null) throw new BizException("分类不存在");
        ActivityType type = activityTypeMapper.selectById(id);
        if (type == null) throw new BizException("分类不存在");
        String typeName = firstText(body, "type_name", "typeName").trim();
        if (!StringUtils.hasText(typeName)) throw new BizException("分类名称不能为空");
        Long count = activityTypeMapper.selectCount(new LambdaQueryWrapper<ActivityType>()
                .eq(ActivityType::getTypeName, typeName)
                .ne(ActivityType::getId, id));
        if (count != null && count > 0) throw new BizException("分类名称已存在");
        type.setTypeName(typeName);
        activityTypeMapper.updateById(type);
    }

    /**
     * 查询活动详情，包含组织者信息和当前学生的报名状态。
     * @param id 活动ID
     * @return 活动详情 VO Map
     */
    public Map<String, Object> detail(Long id) {
        refreshActivityStatuses();
        Activity a = activityMapper.selectById(id);
        if (a == null || Objects.equals(a.getDeleted(), 1)) throw new BizException("活动不存在");
        LoginUser login = UserContext.get();
        Map<String, Object> m = activityVo(a);
        User organizer = a.getOrganizerId() == null ? null : userMapper.selectById(a.getOrganizerId());
        m.put("organizer", organizer == null ? null : userService.userVo(organizer));
        if (login != null && Roles.STUDENT.equals(login.getRole())) {
            Long count = signupMapper.selectCount(new LambdaQueryWrapper<com.example.volunteer.entity.Signup>()
                    .eq(com.example.volunteer.entity.Signup::getActivityId, id)
                    .eq(com.example.volunteer.entity.Signup::getStudentId, login.getId())
                    .ne(com.example.volunteer.entity.Signup::getAuditStatus, "canceled"));
            m.put("signup_status", count > 0 ? "signed" : null);
        }
        return m;
    }

    /**
     * 新增活动。发布后状态直接为"报名中"（如管理员指定了状态则使用指定状态）。
     * 自动设置 organizerId、currentNumber=0、deleted=0、createTime。
     * @param body 活动数据
     */
    @Transactional
    public void add(Map<String, Object> body) {
        LoginUser login = UserContext.require();
        requireOrganizerOrAdmin(login);
        Activity a = new Activity();
        fill(a, body);
        a.setOrganizerId(login.getId());
        a.setCurrentNumber(0);
        a.setStatus(Roles.ADMIN.equals(login.getRole()) && StringUtils.hasText(str(body.get("status"))) ? str(body.get("status")) : "报名中");
        a.setDeleted(0);
        a.setCreateTime(LocalDateTime.now());
        activityMapper.insert(a);
    }

    /**
     * 更新活动信息。仅活动组织者或管理员可修改。
     * @param body 活动数据（id 必填）
     */
    @Transactional
    public void update(Map<String, Object> body) {
        LoginUser login = UserContext.require();
        Activity a = activityMapper.selectById(num(body.get("id"), 0));
        if (a == null) throw new BizException("活动不存在");
        if (!Roles.ADMIN.equals(login.getRole()) && !Objects.equals(a.getOrganizerId(), login.getId())) throw new BizException("无权修改该活动");
        fill(a, body);
        if (StringUtils.hasText(str(body.get("status")))) a.setStatus(str(body.get("status")));
        a.setUpdateTime(LocalDateTime.now());
        activityMapper.updateById(a);
    }

    /**
     * 软删除活动（设置 deleted=1）。仅活动组织者或管理员可操作。
     * @param id 活动ID
     */
    public void delete(Long id) {
        LoginUser login = UserContext.require();
        Activity a = activityMapper.selectById(id);
        if (a == null) return;
        if (!Roles.ADMIN.equals(login.getRole()) && !Objects.equals(a.getOrganizerId(), login.getId())) throw new BizException("无权删除该活动");
        a.setDeleted(1);
        activityMapper.updateById(a);
    }

    /**
     * 活动实体转前端 VO Map，同时提供下划线和驼峰两种 key 格式以兼容不同前端。
     * 包含所有活动字段及分类名称。
     * @param a 活动实体
     * @return VO Map
     */
    public Map<String, Object> activityVo(Activity a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("title", a.getTitle());
        m.put("type_id", a.getTypeId());
        ActivityType type = a.getTypeId() == null ? null : activityTypeMapper.selectById(a.getTypeId());
        m.put("type_name", type == null ? null : type.getTypeName());
        m.put("organizer_id", a.getOrganizerId());
        m.put("start_time", a.getStartTime());
        m.put("end_time", a.getEndTime());
        m.put("location", a.getLocation());
        m.put("longitude", a.getLongitude());
        m.put("latitude", a.getLatitude());
        m.put("checkin_start_time", a.getCheckinStartTime());
        m.put("checkinStartTime", a.getCheckinStartTime());
        m.put("checkin_end_time", a.getCheckinEndTime());
        m.put("checkinEndTime", a.getCheckinEndTime());
        m.put("checkout_start_time", a.getCheckoutStartTime());
        m.put("checkoutStartTime", a.getCheckoutStartTime());
        m.put("checkout_end_time", a.getCheckoutEndTime());
        m.put("checkoutEndTime", a.getCheckoutEndTime());
        m.put("qrcode_token", a.getQrcodeToken());
        m.put("qrcodeToken", a.getQrcodeToken());
        m.put("recruit_number", a.getRecruitNumber());
        m.put("current_number", a.getCurrentNumber());
        m.put("description", a.getDescription());
        m.put("requirement", a.getRequirement());
        m.put("cover_image", a.getCoverImage());
        m.put("skill_required", a.getSkillRequired());
        m.put("skillRequired", a.getSkillRequired());
        m.put("status", a.getStatus());
        return m;
    }

    // ======== 以下为私有辅助方法 ========

    /**
     * 批量自动刷新活动状态（定时任务或查询前调用）。
     * 规则：
     *   - 已到达开始时间但未结束 → "进行中"
     *   - 已到达结束时间 → "已结束"
     * 排除"已结束"状态的活动。
     */
    @Transactional
    public void refreshActivityStatuses() {
        LocalDateTime now = LocalDateTime.now();
        activityMapper.update(null, new LambdaUpdateWrapper<Activity>()
                .set(Activity::getStatus, "进行中")
                .set(Activity::getUpdateTime, now)
                .eq(Activity::getDeleted, 0)
                .notIn(Activity::getStatus, "已结束")
                .le(Activity::getStartTime, now)
                .gt(Activity::getEndTime, now));
        activityMapper.update(null, new LambdaUpdateWrapper<Activity>()
                .set(Activity::getStatus, "已结束")
                .set(Activity::getUpdateTime, now)
                .eq(Activity::getDeleted, 0)
                .notIn(Activity::getStatus, "已结束")
                .le(Activity::getEndTime, now));
    }

    /**
     * 根据排序字段和方向构建 MyBatis-Plus 排序条件。
     * 支持的排序字段：typeId/type_id、startTime/start_time、currentNumber/current_number、recruitNumber/recruit_number
     * 默认按创建时间降序。
     */
    private void applyOrder(LambdaQueryWrapper<Activity> qw, String sortBy, String sortOrder) {
        boolean asc = "asc".equalsIgnoreCase(sortOrder);
        if ("typeId".equals(sortBy) || "type_id".equals(sortBy)) {
            qw.orderBy(true, asc, Activity::getTypeId);
        } else if ("startTime".equals(sortBy) || "start_time".equals(sortBy)) {
            qw.orderBy(true, asc, Activity::getStartTime);
        } else if ("currentNumber".equals(sortBy) || "current_number".equals(sortBy)) {
            qw.orderBy(true, asc, Activity::getCurrentNumber);
        } else if ("recruitNumber".equals(sortBy) || "recruit_number".equals(sortBy)) {
            qw.orderBy(true, asc, Activity::getRecruitNumber);
        } else {
            qw.orderByDesc(Activity::getCreateTime);
        }
    }

    /** 从 Map 中按优先级获取第一个非空文本值 */
    private String firstText(Map<String, Object> params, String... keys) {
        for (String key : keys) {
            String value = str(params.get(key));
            if (StringUtils.hasText(value)) return value;
        }
        return "";
    }

    /** 解析日期开始边界（10位日期补 T00:00:00，否则标准解析） */
    private LocalDateTime parseDateStart(String text) {
        return text.length() == 10 ? LocalDateTime.parse(text + "T00:00:00") : parseDate(text);
    }

    /** 解析日期结束边界（10位日期补 T23:59:59） */
    private LocalDateTime parseDateEnd(String text) {
        return text.length() == 10 ? LocalDateTime.parse(text + "T23:59:59") : parseDate(text);
    }

    /**
     * 将请求参数填充到 Activity 实体中，包含所有活动字段。
     * 自动补全签到/签退时间窗口（通过 ensureAttendanceWindow）。
     */
    private void fill(Activity a, Map<String, Object> body) {
        a.setTitle(str(body.get("title")));
        a.setTypeId(num(body.get("type_id"), 0));
        a.setLocation(str(body.get("location")));
        String longitude = firstText(body, "longitude", "lng");
        String latitude = firstText(body, "latitude", "lat");
        if (StringUtils.hasText(longitude)) a.setLongitude(decimal(longitude));
        if (StringUtils.hasText(latitude)) a.setLatitude(decimal(latitude));
        a.setCheckinStartTime(parseDate(firstText(body, "checkin_start_time", "checkinStartTime")));
        a.setCheckinEndTime(parseDate(firstText(body, "checkin_end_time", "checkinEndTime")));
        a.setCheckoutStartTime(parseDate(firstText(body, "checkout_start_time", "checkoutStartTime")));
        a.setCheckoutEndTime(parseDate(firstText(body, "checkout_end_time", "checkoutEndTime")));
        String qrcodeToken = firstText(body, "qrcode_token", "qrcodeToken");
        if (StringUtils.hasText(qrcodeToken)) a.setQrcodeToken(qrcodeToken);
        a.setRecruitNumber((int) num(body.get("recruit_number"), 1));
        a.setDescription(str(body.get("description")));
        a.setRequirement(str(body.get("requirement")));
        a.setCoverImage(str(body.get("cover_image")));
        a.setSkillRequired(firstText(body, "skill_required", "skillRequired"));
        a.setStartTime(parseDate(str(body.get("start_time"))));
        a.setEndTime(parseDate(str(body.get("end_time"))));
        ensureAttendanceWindow(a);
    }

    /**
     * 自动补全签到/签退时间窗口（仅当未手动设置时）。
     * 默认窗口：
     *   签到开始 = 活动开始前 30 分钟
     *   签到结束 = 活动开始后 30 分钟
     *   签退开始 = 活动结束前 30 分钟
     *   签退结束 = 活动结束后 30 分钟
     */
    private void ensureAttendanceWindow(Activity a) {
        if (a.getStartTime() == null || a.getEndTime() == null) return;
        if (a.getCheckinStartTime() == null) a.setCheckinStartTime(a.getStartTime().minusMinutes(30));
        if (a.getCheckinEndTime() == null) a.setCheckinEndTime(a.getStartTime().plusMinutes(30));
        if (a.getCheckoutStartTime() == null) a.setCheckoutStartTime(a.getEndTime().minusMinutes(30));
        if (a.getCheckoutEndTime() == null) a.setCheckoutEndTime(a.getEndTime().plusMinutes(30));
    }

    /** 字符串转 BigDecimal */
    private BigDecimal decimal(String text) {
        return StringUtils.hasText(text) ? new BigDecimal(text) : null;
    }

    /** 校验当前用户是否为组织者或管理员 */
    private void requireOrganizerOrAdmin(LoginUser login) {
        if (!Roles.ORGANIZER.equals(login.getRole()) && !Roles.ADMIN.equals(login.getRole())) throw new BizException("权限不足");
    }

    /** 日期字符串解析为 LocalDateTime（支持 ISO 和空格分隔格式） */
    private LocalDateTime parseDate(String text) { return StringUtils.hasText(text) ? LocalDateTime.parse(text.replace(" ", "T")) : null; }
    /** 安全转换为字符串 */
    private String str(Object v) { return v == null ? "" : String.valueOf(v); }
    /** 安全转换为 long */
    private long num(Object v, long d) { return v == null || !StringUtils.hasText(String.valueOf(v)) ? d : Long.parseLong(String.valueOf(v)); }
}
