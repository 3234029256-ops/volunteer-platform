package com.example.volunteer.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.volunteer.common.BizException;
import com.example.volunteer.common.Roles;
import com.example.volunteer.config.LoginUser;
import com.example.volunteer.config.UserContext;
import com.example.volunteer.entity.Activity;
import com.example.volunteer.entity.Signup;
import com.example.volunteer.entity.User;
import com.example.volunteer.mapper.ActivityMapper;
import com.example.volunteer.mapper.SignupMapper;
import com.example.volunteer.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 活动报名服务
 * 处理志愿者报名、取消报名、报名审核等核心业务流程。
 * 报名即自动审核通过，同时更新活动的当前报名人数。
 */
@Service
public class SignupService {
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SignupMapper signupMapper;
    private final ActivityMapper activityMapper;
    private final UserMapper userMapper;
    private final ActivityService activityService;
    private final UserService userService;

    /**
     * 构造函数，注入报名、活动、用户 Mapper 和两个 Service。
     */
    public SignupService(SignupMapper signupMapper, ActivityMapper activityMapper, UserMapper userMapper, ActivityService activityService, UserService userService) {
        this.signupMapper = signupMapper;
        this.activityMapper = activityMapper;
        this.userMapper = userMapper;
        this.activityService = activityService;
        this.userService = userService;
    }

    /**
     * 学生报名活动。校验活动状态（报名中）、报名人数上限、重复报名，
     * 通过后自动审核（auditStatus="approved"）并增加活动当前报名人数。
     * @param body 报名数据（activity_id）
     */
    @Transactional
    public void add(Map<String, Object> body) {
        LoginUser login = UserContext.require();
        if (!Roles.STUDENT.equals(login.getRole())) throw new BizException("仅学生可报名");
        Long activityId = num(body.get("activity_id"), 0);
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null || Objects.equals(activity.getDeleted(), 1)) throw new BizException("活动不存在");
        if (!"报名中".equals(activity.getStatus())) throw new BizException("活动不在报名中");
        if (activity.getCurrentNumber() >= activity.getRecruitNumber()) throw new BizException("报名人数已满");
        Signup exists = signupMapper.selectOne(new LambdaQueryWrapper<Signup>().eq(Signup::getActivityId, activityId).eq(Signup::getStudentId, login.getId()).last("limit 1"));
        if (exists != null && !"canceled".equals(exists.getAuditStatus())) throw new BizException("请勿重复报名");
        Signup signup = exists == null ? new Signup() : exists;
        signup.setActivityId(activityId);
        signup.setStudentId(login.getId());
        signup.setAuditStatus("approved");
        signup.setCreateTime(LocalDateTime.now());
        if (exists == null) signupMapper.insert(signup); else signupMapper.updateById(signup);
        activity.setCurrentNumber(activity.getCurrentNumber() + 1);
        activityMapper.updateById(activity);
    }

    /**
     * 取消报名。设置 auditStatus="canceled"，若之前为通过状态则减少活动报名人数。
     * @param body 取消数据（activity_id）
     */
    @Transactional
    public void cancel(Map<String, Object> body) {
        LoginUser login = UserContext.require();
        Long activityId = num(body.get("activity_id"), 0);
        Signup signup = signupMapper.selectOne(new LambdaQueryWrapper<Signup>().eq(Signup::getActivityId, activityId).eq(Signup::getStudentId, login.getId()).last("limit 1"));
        if (signup == null) throw new BizException("未报名该活动");
        if ("approved".equals(signup.getAuditStatus())) adjustNumber(activityId, -1);
        signup.setAuditStatus("canceled");
        signupMapper.updateById(signup);
    }

    /**
     * 查询当前登录学生的所有报名记录，按创建时间降序。
     * @return 报名列表（含活动和学生信息）
     */
    public List<Map<String, Object>> my() {
        LoginUser login = UserContext.require();
        return signupMapper.selectList(new LambdaQueryWrapper<Signup>().eq(Signup::getStudentId, login.getId()).orderByDesc(Signup::getCreateTime))
                .stream().map(this::vo).collect(Collectors.toList());
    }

    /**
     * 审核报名记录。管理员或活动组织者可操作，审核通过/拒绝时同步调整活动报名人数。
     * @param body 审核数据（id、audit_status、audit_remark）
     */
    @Transactional
    public void audit(Map<String, Object> body) {
        LoginUser login = UserContext.require();
        Signup signup = signupMapper.selectById(num(body.get("id"), 0));
        if (signup == null) throw new BizException("报名记录不存在");
        Activity activity = activityMapper.selectById(signup.getActivityId());
        if (!Roles.ADMIN.equals(login.getRole()) && !Objects.equals(activity.getOrganizerId(), login.getId())) throw new BizException("无权审核");
        String old = signup.getAuditStatus();
        String status = StringUtils.hasText(str(body.get("audit_status"))) ? str(body.get("audit_status")) : str(body.get("status"));
        signup.setAuditStatus(status);
        signup.setAuditRemark(str(body.get("audit_remark")));
        signup.setAuditTime(LocalDateTime.now());
        signupMapper.updateById(signup);
        if (!"approved".equals(old) && "approved".equals(status)) adjustNumber(signup.getActivityId(), 1);
        if ("approved".equals(old) && !"approved".equals(status)) adjustNumber(signup.getActivityId(), -1);
    }

    /**
     * 查询所有审核通过的报名记录（成功报名的学生）。
     * 管理员可查看全部记录，组织者仅可查看自己发布活动的报名记录。
     * 每条记录包含学生信息（学号、姓名、学院、联系方式）和参加的活动名称。
     * @return 审核通过的报名记录 VO 列表
     */
    public List<Map<String, Object>> listAllApproved() {
        LoginUser login = UserContext.require();
        List<Signup> all = signupMapper.selectList(
                new LambdaQueryWrapper<Signup>()
                        .eq(Signup::getAuditStatus, "approved")
                        .orderByDesc(Signup::getCreateTime));
        return all.stream()
                .filter(s -> {
                    if (Roles.ADMIN.equals(login.getRole())) return true;
                    Activity act = activityMapper.selectById(s.getActivityId());
                    return act != null && Objects.equals(act.getOrganizerId(), login.getId());
                })
                .map(this::vo).collect(Collectors.toList());
    }

    /**
     * 查询指定活动的报名名单，仅管理员或活动组织者可查看。
     * @param activityId 活动ID
     * @return 报名记录列表（含学生信息）
     */
    public List<Map<String, Object>> listByActivity(Long activityId) {
        LoginUser login = UserContext.require();
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null) throw new BizException("活动不存在");
        if (!Roles.ADMIN.equals(login.getRole()) && !Objects.equals(activity.getOrganizerId(), login.getId())) throw new BizException("无权查看名单");
        return signupMapper.selectList(new LambdaQueryWrapper<Signup>().eq(Signup::getActivityId, activityId).orderByDesc(Signup::getCreateTime))
                .stream().map(this::vo).collect(Collectors.toList());
    }

    /**
     * 校验学生的报名是否已审核通过，用于签到等操作的前置条件检查。
     * @param activityId 活动ID
     * @param studentId  学生ID
     * @return 已审核通过的报名记录
     * @throws BizException 未通过审核时抛出
     */
    public Signup requireApproved(Long activityId, Long studentId) {
        Signup signup = signupMapper.selectOne(new LambdaQueryWrapper<Signup>().eq(Signup::getActivityId, activityId).eq(Signup::getStudentId, studentId).eq(Signup::getAuditStatus, "approved").last("limit 1"));
        if (signup == null) throw new BizException("仅审核通过的报名可操作");
        return signup;
    }

    /**
     * 报名记录转前端 VO，附带活动详情和学生信息。
     * @param signup 报名实体
     * @return VO Map
     */
    private Map<String, Object> vo(Signup signup) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", signup.getId());
        m.put("activity_id", signup.getActivityId());
        m.put("student_id", signup.getStudentId());
        m.put("audit_status", signup.getAuditStatus());
        m.put("audit_remark", signup.getAuditRemark());
        m.put("create_time", signup.getCreateTime());
        Activity activity = activityMapper.selectById(signup.getActivityId());
        User student = userMapper.selectById(signup.getStudentId());
        m.put("activity", activity == null ? null : activityService.activityVo(activity));
        m.put("activity_title", activity == null ? null : activity.getTitle());
        if (activity != null) {
            Map<String, Object> activityVo = activityService.activityVo(activity);
            m.put("activity_status", activityVo.get("status"));
            m.put("activity_start_time", formatTime(activity.getStartTime()));
            m.put("activity_end_time", formatTime(activity.getEndTime()));
            m.put("activity_location", activity.getLocation());
            m.put("activity_type_id", activity.getTypeId());
            m.put("activity_type_name", activityVo.get("type_name"));
        }
        m.put("student", student == null ? null : userService.userVo(student));
        m.put("real_name", student == null ? null : student.getRealName());
        m.put("student_no", student == null ? null : student.getUsername());
        m.put("college", student == null ? null : student.getCollege());
        m.put("phone", student == null ? null : student.getPhone());
        m.put("signup_time", formatTime(signup.getCreateTime()));
        return m;
    }

    /**
     * 调整活动当前报名人数（delta 为正增加，为负减少），结果保证非负。
     */
    private void adjustNumber(Long activityId, int delta) {
        Activity activity = activityMapper.selectById(activityId);
        activity.setCurrentNumber(Math.max(0, activity.getCurrentNumber() + delta));
        activityMapper.updateById(activity);
    }

    /** 时间格式化为 yyyy-MM-dd HH:mm:ss */
    private String formatTime(LocalDateTime time) { return time == null ? "" : time.format(DATE_TIME_FORMATTER); }
    /** 安全转换为字符串 */
    private String str(Object v) { return v == null ? "" : String.valueOf(v); }
    /** 安全转换为 long */
    private long num(Object v, long d) { return v == null || !StringUtils.hasText(String.valueOf(v)) ? d : Long.parseLong(String.valueOf(v)); }
}
