package com.example.volunteer.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.volunteer.common.BizException;
import com.example.volunteer.common.Roles;
import com.example.volunteer.config.UserContext;
import com.example.volunteer.entity.Feedback;
import com.example.volunteer.entity.User;
import com.example.volunteer.mapper.FeedbackMapper;
import com.example.volunteer.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 活动评价反馈服务
 * 学生在完成志愿服务后可以对活动进行评分和文字评价，每个活动仅可评价一次。
 */
@Service
public class FeedbackService {
    private final FeedbackMapper feedbackMapper;
    private final UserMapper userMapper;
    private final SignupService signupService;

    /**
     * 构造函数，注入评价、用户、报名三个依赖。
     * @param feedbackMapper 评价表 Mapper
     * @param userMapper     用户表 Mapper
     * @param signupService  报名服务（用于校验报名状态）
     */
    public FeedbackService(FeedbackMapper feedbackMapper, UserMapper userMapper, SignupService signupService) {
        this.feedbackMapper = feedbackMapper;
        this.userMapper = userMapper;
        this.signupService = signupService;
    }

    /**
     * 学生新增活动评价，需满足：已报名且审核通过、未重复评价。
     * @param body 评价数据（activity_id、score、content）
     */
    public void add(Map<String, Object> body) {
        if (!Roles.STUDENT.equals(UserContext.require().getRole())) throw new BizException("仅学生可评价");
        Long activityId = num(body.get("activity_id"), 0);
        signupService.requireApproved(activityId, UserContext.require().getId());
        Long count = feedbackMapper.selectCount(new LambdaQueryWrapper<Feedback>().eq(Feedback::getActivityId, activityId).eq(Feedback::getStudentId, UserContext.require().getId()));
        if (count > 0) throw new BizException("已评价该活动");
        Feedback f = new Feedback();
        f.setActivityId(activityId);
        f.setStudentId(UserContext.require().getId());
        f.setScore((int) num(body.get("score"), 5));
        f.setContent(str(body.get("content")));
        f.setCreateTime(LocalDateTime.now());
        feedbackMapper.insert(f);
    }

    /**
     * 查询指定活动的所有评价列表，按创建时间降序排列。
     * @param activityId 活动ID
     * @return 评价列表（含学生姓名）
     */
    public List<Map<String, Object>> list(Long activityId) {
        return feedbackMapper.selectList(new LambdaQueryWrapper<Feedback>().eq(Feedback::getActivityId, activityId).orderByDesc(Feedback::getCreateTime))
                .stream().map(this::vo).collect(Collectors.toList());
    }

    /**
     * 将评价实体转换为前端 VO，附带学生真实姓名。
     * @param f 评价实体
     * @return 包含 id、activity_id、student_id、score、content、create_time、real_name 的 Map
     */
    private Map<String, Object> vo(Feedback f) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", f.getId());
        m.put("activity_id", f.getActivityId());
        m.put("student_id", f.getStudentId());
        m.put("score", f.getScore());
        m.put("content", f.getContent());
        m.put("create_time", f.getCreateTime());
        User u = userMapper.selectById(f.getStudentId());
        m.put("real_name", u == null ? "匿名" : u.getRealName());
        return m;
    }

    /** 安全转换为字符串，null 返回空字符串 */
    private String str(Object v) { return v == null ? "" : String.valueOf(v); }
    /** 安全转换为 long，无效时使用默认值 */
    private long num(Object v, long d) { return v == null || !StringUtils.hasText(String.valueOf(v)) ? d : Long.parseLong(String.valueOf(v)); }
}
