package com.example.volunteer.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.volunteer.common.BizException;
import com.example.volunteer.common.Roles;
import com.example.volunteer.config.JwtUtil;
import com.example.volunteer.config.LoginUser;
import com.example.volunteer.config.UserContext;
import com.example.volunteer.entity.User;
import com.example.volunteer.mapper.UserMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 用户管理服务
 * 处理用户注册、登录认证、个人信息管理、状态管理等全生命周期业务。
 * 注册时自动调用 AI 技能匹配服务生成推荐活动分类。
 */
@Service
public class UserService {
    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final AiSkillMatchService aiSkillMatchService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    /**
     * 构造函数，注入用户 Mapper、JWT 工具和 AI 技能匹配服务。
     */
    public UserService(UserMapper userMapper, JwtUtil jwtUtil, AiSkillMatchService aiSkillMatchService) {
        this.userMapper = userMapper;
        this.jwtUtil = jwtUtil;
        this.aiSkillMatchService = aiSkillMatchService;
    }

    /**
     * 用户登录认证。校验用户名密码（BCrypt）、账号状态、角色匹配，
     * 验证通过后生成 JWT Token 并返回用户信息。
     * @param body 登录参数（username、password、role 可选）
     * @return Map 包含 token 和 user 信息
     */
    public Map<String, Object> login(Map<String, Object> body) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, str(body.get("username"))).last("limit 1"));
        if (user == null || !passwordEncoder.matches(str(body.get("password")), user.getPassword())) {
            throw new BizException("用户名或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException("账号已被禁用，请联系管理员");
        }
        String role = str(body.get("role"));
        if (StringUtils.hasText(role) && !role.equals(user.getRole())) {
            throw new BizException("账号身份不匹配");
        }
        Map<String, Object> data = new HashMap<>();
        data.put("token", jwtUtil.createToken(user));
        data.put("user", userVo(user));
        return data;
    }

    /**
     * 用户注册。校验必填字段（用户名、密码、姓名、手机号、技能特长）、
     * 唯一性（用户名、手机号）、手机号格式，密码 BCrypt 加密存储，
     * 自动调用 AI 技能匹配生成推荐活动分类。
     * @param body 注册参数
     */
    @Transactional
    public void register(Map<String, Object> body) {
        String username = str(body.get("username"));
        String phone = str(body.get("phone"));
        String password = str(body.get("password"));
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) throw new BizException("用户名和密码不能为空");
        if (!StringUtils.hasText(str(body.get("real_name")))) throw new BizException("姓名不能为空");
        if (!StringUtils.hasText(phone)) throw new BizException("手机号不能为空");
        if (!phone.matches("^1\\d{10}$")) throw new BizException("手机号格式不正确");
        if (!StringUtils.hasText(str(body.get("skill_tags")))) throw new BizException("技能特长不能为空");
        if (userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, username)) > 0) throw new BizException("用户名已存在");
        if (StringUtils.hasText(phone) && userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getPhone, phone)) > 0) throw new BizException("手机号已存在");
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setRealName(str(body.get("real_name")));
        user.setPhone(phone);
        user.setCollege(str(body.get("college")));
        user.setMajor(str(body.get("major")));
        user.setSkillTags(str(body.get("skill_tags")));
        user.setAiRecommendedTypeIds(aiSkillMatchService.matchRecommendedTypeIds(user.getSkillTags()));
        user.setRegisterMode(StringUtils.hasText(str(body.get("register_mode"))) ? str(body.get("register_mode")) : "normal");
        user.setAiProfileSummary(str(body.get("ai_profile_summary")));
        user.setRole(Roles.STUDENT);
        user.setStatus(1);
        user.setDeleted(0);
        user.setCreateTime(LocalDateTime.now());
        userMapper.insert(user);
    }

    /**
     * 获取当前登录用户的详细信息。
     * @return 用户 VO Map
     */
    public Map<String, Object> info() {
        return userVo(userMapper.selectById(UserContext.require().getId()));
    }

    /**
     * 注册时实时校验字段唯一性（用户名/学号、手机号、姓名）。
     * @param field 字段名（username/studentNo/phone/real_name/name）
     * @param value 字段值
     * @return Map 包含 exists 和 message
     */
    public Map<String, Object> registerCheck(String field, String value) {
        String normalized = str(field);
        String text = str(value).trim();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("field", normalized);
        result.put("value", text);
        result.put("exists", false);
        result.put("message", "可使用");
        if (!StringUtils.hasText(text)) {
            return result;
        }
        Long count = 0L;
        String label = "该信息";
        if ("username".equals(normalized) || "studentNo".equals(normalized)) {
            count = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, text));
            label = "学号 / 登录名";
        } else if ("phone".equals(normalized)) {
            count = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getPhone, text));
            label = "手机号";
        } else if ("real_name".equals(normalized) || "name".equals(normalized)) {
            count = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getRealName, text));
            label = "姓名";
        }
        boolean exists = count != null && count > 0;
        result.put("exists", exists);
        result.put("message", exists ? label + "已存在，请更换" : label + "可使用");
        return result;
    }

    /**
     * 更新当前用户个人信息。技能标签变更时自动重新匹配 AI 推荐分类。
     * @param body 可更新字段（phone、real_name、college、major、skill_tags/skillTags）
     */
    public void update(Map<String, Object> body) {
        LoginUser login = UserContext.require();
        User user = userMapper.selectById(login.getId());
        String phone = str(body.get("phone"));
        if (StringUtils.hasText(phone)) {
            Long count = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getPhone, phone).ne(User::getId, login.getId()));
            if (count > 0) throw new BizException("手机号已存在");
            user.setPhone(phone);
        }
        if (body.containsKey("real_name")) user.setRealName(str(body.get("real_name")));
        if (body.containsKey("college")) user.setCollege(str(body.get("college")));
        if (body.containsKey("major")) user.setMajor(str(body.get("major")));
        if (body.containsKey("skill_tags")) user.setSkillTags(str(body.get("skill_tags")));
        if (body.containsKey("skillTags")) user.setSkillTags(str(body.get("skillTags")));
        if (user.getSkillTags() != null && user.getSkillTags().length() > 255) throw new BizException("个人特长不能超过255个字符");
        if (body.containsKey("skill_tags") || body.containsKey("skillTags")) {
            user.setAiRecommendedTypeIds(aiSkillMatchService.matchRecommendedTypeIds(user.getSkillTags()));
        }
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);
    }

    /**
     * 管理员启用/禁用用户账号。
     * 安全限制：不能禁用自己、不能禁用其他管理员。
     * @param id     用户ID
     * @param status 状态值（0=禁用, 1=启用）
     */
    public void updateUserStatus(Long id, Integer status) {
        LoginUser login = UserContext.require();
        if (!Roles.ADMIN.equals(login.getRole())) throw new BizException("权限不足");
        if (id == null) throw new BizException("用户不存在");
        if (login.getId().equals(id)) throw new BizException("不能禁用当前管理员账号");
        User user = userMapper.selectById(id);
        if (user == null || (user.getDeleted() != null && user.getDeleted() == 1)) throw new BizException("用户不存在");
        if (Roles.ADMIN.equals(user.getRole())) throw new BizException("不能禁用管理员账号");
        if (status == null || (status != 0 && status != 1)) throw new BizException("状态参数错误");
        user.setStatus(status);
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);
    }

    /**
     * 管理员分页查询用户列表，支持按角色、学院、关键词筛选。
     * @param params 分页参数（page/size）和筛选条件（role/college/keyword）
     * @return 用户分页数据（VO 格式）
     */
    public IPage<Map<String, Object>> list(Map<String, Object> params) {
        if (!Roles.ADMIN.equals(UserContext.require().getRole())) throw new BizException("权限不足");
        Page<User> page = new Page<>(longVal(params.get("page"), 1), longVal(params.get("size"), 10));
        LambdaQueryWrapper<User> qw = new LambdaQueryWrapper<User>().eq(User::getDeleted, 0);
        String role = str(params.get("role"));
        String college = str(params.get("college"));
        String keyword = str(params.get("keyword"));
        if (StringUtils.hasText(role)) qw.eq(User::getRole, role);
        if (StringUtils.hasText(college)) qw.eq(User::getCollege, college);
        if (StringUtils.hasText(keyword)) qw.and(w -> w.like(User::getUsername, keyword).or().like(User::getRealName, keyword).or().like(User::getPhone, keyword));
        return userMapper.selectPage(page, qw.orderByDesc(User::getCreateTime)).convert(this::userVo);
    }

    /**
     * 用户实体转前端 VO Map，同时提供下划线和驼峰两种 key 格式以兼容不同前端。
     * @param user 用户实体
     * @return VO Map
     */
    public Map<String, Object> userVo(User user) {
        Map<String, Object> m = new LinkedHashMap<>();
        if (user == null) return m;
        m.put("id", user.getId());
        m.put("username", user.getUsername());
        m.put("real_name", user.getRealName());
        m.put("phone", user.getPhone());
        m.put("college", user.getCollege());
        m.put("major", user.getMajor());
        m.put("skill_tags", user.getSkillTags() == null ? "" : user.getSkillTags());
        m.put("skillTags", user.getSkillTags() == null ? "" : user.getSkillTags());
        m.put("ai_recommended_type_ids", user.getAiRecommendedTypeIds() == null ? "" : user.getAiRecommendedTypeIds());
        m.put("aiRecommendedTypeIds", user.getAiRecommendedTypeIds() == null ? "" : user.getAiRecommendedTypeIds());
        m.put("register_mode", user.getRegisterMode());
        m.put("ai_profile_summary", user.getAiProfileSummary());
        m.put("role", user.getRole());
        m.put("status", user.getStatus());
        m.put("create_time", user.getCreateTime());
        return m;
    }

    /** 安全转换为字符串，null 返回空字符串 */
    private String str(Object value) { return value == null ? "" : String.valueOf(value); }
    /** 安全转换为 long，无效时使用默认值 */
    private long longVal(Object value, long def) { return value == null || !StringUtils.hasText(String.valueOf(value)) ? def : Long.parseLong(String.valueOf(value)); }
}
