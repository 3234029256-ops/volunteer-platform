package com.example.volunteer.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.volunteer.entity.User;
import com.example.volunteer.mapper.UserMapper;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class DataInitializer implements CommandLineRunner {
    private final UserMapper userMapper;
    private final JdbcTemplate jdbcTemplate;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    /**
     * 方法说明：`DataInitializer` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `userMapper`、`jdbcTemplate` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    public DataInitializer(UserMapper userMapper, JdbcTemplate jdbcTemplate) {
        this.userMapper = userMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 方法说明：`run` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `args` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    @Override
    public void run(String... args) {
        migrateAttendanceSchema();
        backfillActivityFields();
        createIfAbsent("admin", "系统管理员", "admin", "信息中心", "18800000000");
        createIfAbsent("organizer", "活动负责人", "organizer", "校团委", "18800000001");
        createIfAbsent("student", "演示学生", "student", "计算机学院", "18800000002");
        seedAttendanceIfEmpty();
    }

    /**
     * 方法说明：`migrateAttendanceSchema` 用于完成当前类中的核心业务处理逻辑。
     * 输入：无显式参数，主要从当前服务状态、上下文或系统环境读取数据。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    private void migrateAttendanceSchema() {
        addColumnIfAbsent("user", "skill_tags", "VARCHAR(255) NOT NULL DEFAULT '' COMMENT '技能特长'");
        addColumnIfAbsent("user", "ai_recommended_type_ids", "VARCHAR(255) NOT NULL DEFAULT '' COMMENT 'AI推荐活动分类ID集合'");
        addColumnIfAbsent("user", "register_mode", "VARCHAR(30) DEFAULT 'normal' COMMENT '注册方式'");
        addColumnIfAbsent("user", "ai_profile_summary", "TEXT COMMENT 'AI整理的个人简介'");

        addColumnIfAbsent("activity", "skill_required", "VARCHAR(255) DEFAULT '' COMMENT '活动所需技能'");
        dropColumnIfExists("activity", "ai_summary");
        dropColumnIfExists("activity", "ai_tags");

        addColumnIfAbsent("activity", "longitude", "DECIMAL(10,6)");
        addColumnIfAbsent("activity", "latitude", "DECIMAL(10,6)");
        addColumnIfAbsent("activity", "checkin_start_time", "DATETIME");
        addColumnIfAbsent("activity", "checkin_end_time", "DATETIME");
        addColumnIfAbsent("activity", "checkout_start_time", "DATETIME");
        addColumnIfAbsent("activity", "checkout_end_time", "DATETIME");
        addColumnIfAbsent("activity", "qrcode_token", "VARCHAR(64)");

        addColumnIfAbsent("attendance", "checkin_status", "VARCHAR(20) DEFAULT 'not_checked'");
        addColumnIfAbsent("attendance", "checkout_status", "VARCHAR(20) DEFAULT 'not_checked'");
        addColumnIfAbsent("attendance", "service_minutes", "INT DEFAULT 0");
        addColumnIfAbsent("attendance", "checkin_photo_url", "VARCHAR(500)");
        addColumnIfAbsent("attendance", "checkout_photo_url", "VARCHAR(500)");
        addColumnIfAbsent("attendance", "checkin_lng", "DECIMAL(10,6)");
        addColumnIfAbsent("attendance", "checkin_lat", "DECIMAL(10,6)");
        addColumnIfAbsent("attendance", "checkout_lng", "DECIMAL(10,6)");
        addColumnIfAbsent("attendance", "checkout_lat", "DECIMAL(10,6)");
        addColumnIfAbsent("attendance", "checkin_method", "VARCHAR(20)");
        addColumnIfAbsent("attendance", "checkout_method", "VARCHAR(20)");
        addColumnIfAbsent("attendance", "remark", "VARCHAR(500)");
        addColumnIfAbsent("attendance", "update_time", "DATETIME");

        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS attendance_appeal (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT," +
                "attendance_id BIGINT," +
                "activity_id BIGINT NOT NULL," +
                "student_id BIGINT NOT NULL," +
                "appeal_type VARCHAR(30)," +
                "reason VARCHAR(500)," +
                "evidence_url VARCHAR(500)," +
                "requested_checkin_time DATETIME," +
                "requested_checkout_time DATETIME," +
                "status VARCHAR(20) DEFAULT 'pending'," +
                "reviewer_id BIGINT," +
                "review_comment VARCHAR(500)," +
                "create_time DATETIME," +
                "review_time DATETIME" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS attendance_operation_log (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT," +
                "operator_id BIGINT," +
                "operator_role VARCHAR(20)," +
                "activity_id BIGINT," +
                "student_id BIGINT," +
                "operation_type VARCHAR(30)," +
                "before_data TEXT," +
                "after_data TEXT," +
                "create_time DATETIME" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
    }

    /**
     * 方法说明：`backfillActivityFields` 用于完成当前类中的核心业务处理逻辑。
     * 输入：无显式参数，主要从当前服务状态、上下文或系统环境读取数据。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    private void backfillActivityFields() {
        jdbcTemplate.update("UPDATE activity SET longitude = CASE id " +
                "WHEN 1 THEN 110.305916 WHEN 2 THEN 110.410200 WHEN 3 THEN 110.374600 WHEN 4 THEN 110.331300 " +
                "WHEN 5 THEN 110.307200 WHEN 6 THEN 110.362200 WHEN 7 THEN 110.383500 WHEN 8 THEN 110.387900 " +
                "WHEN 9 THEN 110.286800 WHEN 10 THEN 110.361800 WHEN 11 THEN 110.360700 WHEN 12 THEN 110.235500 " +
                "WHEN 13 THEN 110.411300 ELSE longitude END, " +
                "latitude = CASE id " +
                "WHEN 1 THEN 21.151600 WHEN 2 THEN 21.204900 WHEN 3 THEN 21.280300 WHEN 4 THEN 21.262700 " +
                "WHEN 5 THEN 21.149800 WHEN 6 THEN 21.273100 WHEN 7 THEN 21.231600 WHEN 8 THEN 21.275800 " +
                "WHEN 9 THEN 21.148900 WHEN 10 THEN 21.273900 WHEN 11 THEN 21.272800 WHEN 12 THEN 21.263500 " +
                "WHEN 13 THEN 21.205600 ELSE latitude END " +
                "WHERE longitude IS NULL OR latitude IS NULL");

        jdbcTemplate.update("UPDATE activity SET " +
                "checkin_start_time = COALESCE(checkin_start_time, DATE_SUB(start_time, INTERVAL 30 MINUTE)), " +
                "checkin_end_time = COALESCE(checkin_end_time, DATE_ADD(start_time, INTERVAL 30 MINUTE)), " +
                "checkout_start_time = COALESCE(checkout_start_time, DATE_SUB(end_time, INTERVAL 30 MINUTE)), " +
                "checkout_end_time = COALESCE(checkout_end_time, DATE_ADD(end_time, INTERVAL 30 MINUTE)) " +
                "WHERE start_time IS NOT NULL AND end_time IS NOT NULL");

        jdbcTemplate.update("UPDATE activity SET qrcode_token = CONCAT('ACT-', id, '-', DATE_FORMAT(COALESCE(start_time, create_time, NOW()), '%Y%m%d%H%i%s')) " +
                "WHERE qrcode_token IS NULL OR qrcode_token = ''");

        jdbcTemplate.update("UPDATE activity SET skill_required = CASE id " +
                "WHEN 1 THEN '路线引导、沟通表达、行李搬运' WHEN 2 THEN '宣传讲解、沟通表达、秩序维护' " +
                "WHEN 3 THEN '环保分类、户外协作、记录整理' WHEN 4 THEN '教学辅导、阅读陪伴、科学实验' " +
                "WHEN 5 THEN '赛事服务、路线引导、应急协助' WHEN 6 THEN '耐心陪伴、文艺表演、手机辅导' " +
                "WHEN 7 THEN '植物科普、游客讲解、标识整理' WHEN 8 THEN '海洋保护、垃圾分类、数据记录' " +
                "WHEN 9 THEN '游客引导、文明宣传、秩序维护' WHEN 10 THEN '文化讲解、表达能力、历史知识' " +
                "WHEN 11 THEN '文明劝导、垃圾分类、沟通表达' WHEN 12 THEN '旅客引导、应变能力、秩序维护' " +
                "WHEN 13 THEN '环保宣传、手工创意、摊位运营' ELSE skill_required END " +
                "WHERE skill_required IS NULL OR skill_required = ''");

        jdbcTemplate.update("UPDATE activity SET cover_image = CASE type_id " +
                "WHEN 1 THEN 'https://images.unsplash.com/photo-1523050854058-8df90110c9f1?auto=format&fit=crop&w=900&q=80' " +
                "WHEN 2 THEN 'https://images.unsplash.com/photo-1559027615-cd4628902d4a?auto=format&fit=crop&w=900&q=80' " +
                "WHEN 3 THEN 'https://images.unsplash.com/photo-1532996122724-e3c354a0b15b?auto=format&fit=crop&w=900&q=80' " +
                "WHEN 4 THEN 'https://images.unsplash.com/photo-1509062522246-3755977927d7?auto=format&fit=crop&w=900&q=80' " +
                "WHEN 5 THEN 'https://images.unsplash.com/photo-1540575467063-178a50c2df87?auto=format&fit=crop&w=900&q=80' " +
                "WHEN 6 THEN 'https://images.unsplash.com/photo-1513159446162-54eb8bdaa79b?auto=format&fit=crop&w=900&q=80' " +
                "WHEN 7 THEN 'https://images.unsplash.com/photo-1566127992631-137a642a90f4?auto=format&fit=crop&w=900&q=80' " +
                "ELSE 'https://images.unsplash.com/photo-1469571486292-0ba58a3f068b?auto=format&fit=crop&w=900&q=80' END " +
                "WHERE cover_image IS NULL OR cover_image = ''");
    }

    /**
     * 方法说明：`addColumnIfAbsent` 用于接收新增数据，校验后写入数据库。
     * 输入：参数 `tableName`、`columnName`、`definition` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：无返回值时通过数据库变更、异常信息或统一响应对象体现处理结果。
     */
    private void addColumnIfAbsent(String tableName, String columnName, String definition) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?",
                Integer.class,
                tableName,
                columnName
        );
        if (count == null || count == 0) {
            jdbcTemplate.execute("ALTER TABLE " + tableName + " ADD COLUMN " + columnName + " " + definition);
        }
    }

    /**
     * 方法说明：`dropColumnIfExists` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `tableName`、`columnName` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    private void dropColumnIfExists(String tableName, String columnName) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?",
                Integer.class,
                tableName,
                columnName
        );
        if (count != null && count > 0) {
            jdbcTemplate.execute("ALTER TABLE " + tableName + " DROP COLUMN " + columnName);
        }
    }

    /**
     * 方法说明：`seedAttendanceIfEmpty` 用于在 attendance 表为空时插入演示签到数据。
     * 输入：无显式参数，主要从当前服务状态、上下文或系统环境读取数据。
     * 功能：为已结束的活动创建签到/签退记录，使签到与时长管理页面有数据可展示。
     * 输出：无返回值时通过数据库变更、异常信息或统一响应对象体现处理结果。
     */
    private void seedAttendanceIfEmpty() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM attendance", Long.class);
        if (count != null && count > 0) return;

        // 活动3：滨湖公园环保清洁行动（已结束）4条签到记录
        // signup_id: 8→student 3, 9→student 5, 10→student 7, 11→student 10
        jdbcTemplate.update("INSERT INTO attendance (id, signup_id, activity_id, student_id, checkin_time, checkout_time, checkin_status, checkout_status, service_minutes, service_hours, confirm_status, remark, create_time, update_time) VALUES " +
                "(1, 8, 3, 3, '2026-04-22 08:25:00', '2026-04-22 11:35:00', 'checked', 'checked', 190, 3.17, 'confirmed', '', '2026-04-22 08:25:00', '2026-04-22 11:35:00')," +
                "(2, 9, 3, 5, '2026-04-22 08:30:00', '2026-04-22 11:30:00', 'checked', 'checked', 180, 3.00, 'confirmed', '', '2026-04-22 08:30:00', '2026-04-22 11:30:00')," +
                "(3, 10, 3, 7, '2026-04-22 08:28:00', '2026-04-22 11:25:00', 'checked', 'checked', 177, 2.95, 'confirmed', '', '2026-04-22 08:28:00', '2026-04-22 11:25:00')," +
                "(4, 11, 3, 10, '2026-04-22 08:35:00', '2026-04-22 11:20:00', 'checked', 'checked', 165, 2.75, 'confirmed', '提前离场报备', '2026-04-22 08:35:00', '2026-04-22 11:20:00')");

        // 活动6：寸金敬老院陪伴服务（已结束）3条签到记录
        // signup_id: 12→student 4, 13→student 6, 14→student 11
        jdbcTemplate.update("INSERT INTO attendance (id, signup_id, activity_id, student_id, checkin_time, checkout_time, checkin_status, checkout_status, service_minutes, service_hours, confirm_status, remark, create_time, update_time) VALUES " +
                "(5, 12, 6, 4, '2026-03-15 08:55:00', '2026-03-15 11:35:00', 'checked', 'checked', 160, 2.67, 'confirmed', '', '2026-03-15 08:55:00', '2026-03-15 11:35:00')," +
                "(6, 13, 6, 6, '2026-03-15 09:00:00', '2026-03-15 11:30:00', 'checked', 'checked', 150, 2.50, 'confirmed', '表演了诗朗诵节目', '2026-03-15 09:00:00', '2026-03-15 11:30:00')," +
                "(7, 14, 6, 11, '2026-03-15 09:05:00', '2026-03-15 11:30:00', 'checked', 'checked', 145, 2.42, 'confirmed', '', '2026-03-15 09:05:00', '2026-03-15 11:30:00')");

        // 活动7：南国热带花园生态科普志愿行（已结束）3条签到记录
        // signup_id: 15→student 6, 16→student 8, 17→student 13
        jdbcTemplate.update("INSERT INTO attendance (id, signup_id, activity_id, student_id, checkin_time, checkout_time, checkin_status, checkout_status, service_minutes, service_hours, confirm_status, remark, create_time, update_time) VALUES " +
                "(8, 15, 7, 6, '2026-04-12 08:50:00', '2026-04-12 16:10:00', 'checked', 'checked', 440, 7.33, 'confirmed', '', '2026-04-12 08:50:00', '2026-04-12 16:10:00')," +
                "(9, 16, 7, 8, '2026-04-12 09:00:00', '2026-04-12 16:00:00', 'checked', 'checked', 420, 7.00, 'confirmed', '', '2026-04-12 09:00:00', '2026-04-12 16:00:00')," +
                "(10, 17, 7, 13, '2026-04-12 08:55:00', '2026-04-12 15:55:00', 'checked', 'checked', 420, 7.00, 'confirmed', '', '2026-04-12 08:55:00', '2026-04-12 15:55:00')");
    }

    /**
     * 方法说明：`createIfAbsent` 用于接收新增数据，校验后写入数据库。
     * 输入：参数 `username`、`realName`、`role`、`college`、`phone` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    private void createIfAbsent(String username, String realName, String role, String college, String phone) {
        Long count = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (count != null && count > 0) {
            return;
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode("123456"));
        user.setRealName(realName);
        user.setRole(role);
        user.setCollege(college);
        user.setPhone(phone);
        user.setSkillTags("student".equals(role) ? "摄影、视频剪辑、沟通表达" : "");
        user.setRegisterMode("normal");
        user.setStatus(1);
        user.setDeleted(0);
        user.setCreateTime(LocalDateTime.now());
        userMapper.insert(user);
    }
}
