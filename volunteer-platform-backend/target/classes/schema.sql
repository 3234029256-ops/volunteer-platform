CREATE DATABASE IF NOT EXISTS volunteer_platform DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE volunteer_platform;

CREATE TABLE IF NOT EXISTS user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(64) NOT NULL,
  password VARCHAR(120) NOT NULL,
  real_name VARCHAR(64),
  phone VARCHAR(20),
  college VARCHAR(64),
  major VARCHAR(64),
  role VARCHAR(20) NOT NULL,
  skill_tags VARCHAR(255) NOT NULL DEFAULT '',
  ai_recommended_type_ids VARCHAR(255) NOT NULL DEFAULT '',
  register_mode VARCHAR(30) DEFAULT 'normal',
  ai_profile_summary TEXT,
  status TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME,
  update_time DATETIME,
  UNIQUE KEY uk_user_username (username),
  UNIQUE KEY uk_user_phone (phone),
  INDEX idx_user_role_college (role, college)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS activity_type (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  type_name VARCHAR(64) NOT NULL,
  UNIQUE KEY uk_activity_type_name (type_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS activity (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  title VARCHAR(100) NOT NULL,
  type_id BIGINT,
  organizer_id BIGINT,
  start_time DATETIME,
  end_time DATETIME,
  location VARCHAR(200),
  longitude DECIMAL(10,6),
  latitude DECIMAL(10,6),
  checkin_start_time DATETIME,
  checkin_end_time DATETIME,
  checkout_start_time DATETIME,
  checkout_end_time DATETIME,
  qrcode_token VARCHAR(64),
  recruit_number INT DEFAULT 0,
  current_number INT DEFAULT 0,
  description TEXT,
  requirement TEXT,
  cover_image VARCHAR(500),
  skill_required VARCHAR(255) DEFAULT '',
  status VARCHAR(20) DEFAULT '报名中',
  deleted TINYINT DEFAULT 0,
  create_time DATETIME,
  update_time DATETIME,
  INDEX idx_activity_skill_required (skill_required),
  INDEX idx_activity_type_status_start (type_id, status, start_time),
  INDEX idx_activity_organizer (organizer_id),
  INDEX idx_activity_deleted_status (deleted, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS signup (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  activity_id BIGINT NOT NULL,
  student_id BIGINT NOT NULL,
  audit_status VARCHAR(20) DEFAULT 'pending',
  audit_remark VARCHAR(255),
  create_time DATETIME,
  audit_time DATETIME,
  UNIQUE KEY uk_signup_activity_student (activity_id, student_id),
  INDEX idx_signup_activity (activity_id),
  INDEX idx_signup_student (student_id),
  INDEX idx_signup_audit_status (audit_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS attendance (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  signup_id BIGINT,
  activity_id BIGINT NOT NULL,
  student_id BIGINT NOT NULL,
  checkin_time DATETIME,
  checkout_time DATETIME,
  checkin_status VARCHAR(20) DEFAULT 'not_checked',
  checkout_status VARCHAR(20) DEFAULT 'not_checked',
  service_minutes INT DEFAULT 0,
  service_hours DECIMAL(8,2),
  checkin_photo_url VARCHAR(500),
  checkout_photo_url VARCHAR(500),
  checkin_lng DECIMAL(10,6),
  checkin_lat DECIMAL(10,6),
  checkout_lng DECIMAL(10,6),
  checkout_lat DECIMAL(10,6),
  checkin_method VARCHAR(20),
  checkout_method VARCHAR(20),
  confirm_status VARCHAR(20) DEFAULT 'pending',
  remark VARCHAR(500),
  create_time DATETIME,
  update_time DATETIME,
  UNIQUE KEY uk_attendance_activity_student (activity_id, student_id),
  INDEX idx_attendance_activity (activity_id),
  INDEX idx_attendance_student (student_id),
  INDEX idx_attendance_confirm_status (confirm_status),
  INDEX idx_attendance_student_confirm (student_id, confirm_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS attendance_appeal (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  attendance_id BIGINT,
  activity_id BIGINT NOT NULL,
  student_id BIGINT NOT NULL,
  appeal_type VARCHAR(30),
  reason VARCHAR(500),
  evidence_url VARCHAR(500),
  requested_checkin_time DATETIME,
  requested_checkout_time DATETIME,
  status VARCHAR(20) DEFAULT 'pending',
  reviewer_id BIGINT,
  review_comment VARCHAR(500),
  create_time DATETIME,
  review_time DATETIME,
  INDEX idx_attendance_appeal_activity (activity_id),
  INDEX idx_attendance_appeal_student (student_id),
  INDEX idx_attendance_appeal_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS attendance_operation_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  operator_id BIGINT,
  operator_role VARCHAR(20),
  activity_id BIGINT,
  student_id BIGINT,
  operation_type VARCHAR(30),
  before_data TEXT,
  after_data TEXT,
  create_time DATETIME,
  INDEX idx_attendance_log_activity (activity_id),
  INDEX idx_attendance_log_operator (operator_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS feedback (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  activity_id BIGINT NOT NULL,
  student_id BIGINT NOT NULL,
  score INT DEFAULT 5,
  content TEXT,
  create_time DATETIME,
  UNIQUE KEY uk_feedback_activity_student (activity_id, student_id),
  INDEX idx_feedback_activity (activity_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS notice (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  title VARCHAR(100) NOT NULL,
  content TEXT,
  status VARCHAR(20) DEFAULT 'published',
  creator_id BIGINT,
  create_time DATETIME,
  update_time DATETIME,
  INDEX idx_notice_status_create_time (status, create_time),
  INDEX idx_notice_creator (creator_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS operation_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT,
  operation VARCHAR(100) NOT NULL,
  module VARCHAR(64) NOT NULL,
  operation_time DATETIME NOT NULL,
  ip_address VARCHAR(64),
  INDEX idx_operation_log_user_time (user_id, operation_time),
  INDEX idx_operation_log_module (module)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DELETE FROM attendance;
DELETE FROM feedback;
DELETE FROM signup;
DELETE FROM activity;
DELETE FROM notice;
DELETE FROM operation_log;
DELETE FROM user;
DELETE FROM activity_type;

INSERT INTO activity_type (id, type_name) VALUES
(1, '校园服务'),
(2, '社区服务'),
(3, '环保公益'),
(4, '支教助学'),
(5, '赛事服务'),
(6, '关爱老人'),
(7, '文化传承'),
(8, '应急救援')
ON DUPLICATE KEY UPDATE
  type_name = VALUES(type_name);
INSERT INTO user (id, username, password, real_name, phone, college, major, role, status, deleted, create_time, update_time) VALUES
(1, 'admin', '$2a$10$Ir5cm73vwteK5WUZCOCmK.d0Wbxrv053XWM3eNcZEbTPIYzWC4k7G', '系统管理员', '18800000000', '信息中心', NULL, 'admin', 1, 0, '2026-05-06 23:10:08', '2026-05-07 14:34:01'),
(2, 'organizer', '$2a$10$Ir5cm73vwteK5WUZCOCmK.d0Wbxrv053XWM3eNcZEbTPIYzWC4k7G', '活动负责人', '18800000001', '校团委', NULL, 'organizer', 1, 0, '2026-05-06 23:10:08', '2026-05-07 14:34:01'),
(3, '2023108040301', '$2a$10$G8rGN7e8yKlBOKI.4UJIW.wnFOL6tP6VvrUZbERcWOaaBUtT2aclu', '陈雨桐', '13710592001', '计算机工程学院', '计算机科学与技术', 'student', 1, 0, '2026-05-07 00:14:33', NULL),
(4, '2023108040302', '$2a$10$G8rGN7e8yKlBOKI.4UJIW.wnFOL6tP6VvrUZbERcWOaaBUtT2aclu', '李明远', '13710592002', '外国语学院', '英语', 'student', 1, 0, '2026-05-07 00:15:10', NULL),
(5, '2023108040303', '$2a$10$G8rGN7e8yKlBOKI.4UJIW.wnFOL6tP6VvrUZbERcWOaaBUtT2aclu', '王晓雨', '13710592003', '经济管理学院', '会计学', 'student', 1, 0, '2026-05-07 00:16:22', NULL),
(6, '2023108040304', '$2a$10$G8rGN7e8yKlBOKI.4UJIW.wnFOL6tP6VvrUZbERcWOaaBUtT2aclu', '赵思涵', '13710592004', '海洋与气象学院', '海洋科学', 'student', 1, 0, '2026-05-07 00:17:05', NULL),
(7, '2023108040305', '$2a$10$G8rGN7e8yKlBOKI.4UJIW.wnFOL6tP6VvrUZbERcWOaaBUtT2aclu', '张浩然', '13710592005', '机械工程学院', '机械设计制造及其自动化', 'student', 1, 0, '2026-05-07 00:18:40', NULL),
(8, '2023108040306', '$2a$10$G8rGN7e8yKlBOKI.4UJIW.wnFOL6tP6VvrUZbERcWOaaBUtT2aclu', '刘佳琪', '13710592006', '文学与新闻传播学院', '汉语言文学', 'student', 1, 0, '2026-05-07 00:19:55', NULL),
(9, '2023108040307', '$2a$10$G8rGN7e8yKlBOKI.4UJIW.wnFOL6tP6VvrUZbERcWOaaBUtT2aclu', '周子涵', '13710592007', '法政学院', '法学', 'student', 1, 0, '2026-05-07 00:21:30', NULL),
(10, '2023108040308', '$2a$10$G8rGN7e8yKlBOKI.4UJIW.wnFOL6tP6VvrUZbERcWOaaBUtT2aclu', '吴思远', '13710592008', '化学与环境学院', '环境工程', 'student', 1, 0, '2026-05-07 00:22:18', NULL),
(11, '2023108040309', '$2a$10$G8rGN7e8yKlBOKI.4UJIW.wnFOL6tP6VvrUZbERcWOaaBUtT2aclu', '郑晓琳', '13710592009', '水产学院', '水产养殖学', 'student', 1, 0, '2026-05-07 00:23:45', NULL),
(12, '2023108040310', '$2a$10$G8rGN7e8yKlBOKI.4UJIW.wnFOL6tP6VvrUZbERcWOaaBUtT2aclu', '黄俊杰', '13710592010', '滨海农业学院', '农学', 'student', 1, 0, '2026-05-07 00:25:12', NULL),
(13, '2023108040311', '$2a$10$G8rGN7e8yKlBOKI.4UJIW.wnFOL6tP6VvrUZbERcWOaaBUtT2aclu', '林嘉欣', '13710592011', '管理学院', '公共事业管理', 'student', 1, 0, '2026-05-07 00:26:30', NULL),
(14, '2023108040312', '$2a$10$G8rGN7e8yKlBOKI.4UJIW.wnFOL6tP6VvrUZbERcWOaaBUtT2aclu', '何志强', '13710592012', '食品科学与工程学院', '食品科学与工程', 'student', 1, 0, '2026-05-07 00:27:55', NULL),
(15, '2023108040313', '$2a$10$G8rGN7e8yKlBOKI.4UJIW.wnFOL6tP6VvrUZbERcWOaaBUtT2aclu', '曹仲贤', '13710592992', '计算机工程学院', '计算机科学与技术', 'student', 1, 0, '2026-05-07 00:14:33', NULL)
ON DUPLICATE KEY UPDATE
  password = VALUES(password),
  real_name = VALUES(real_name),
  phone = VALUES(phone),
  college = VALUES(college),
  major = VALUES(major),
  role = VALUES(role),
  status = VALUES(status),
  deleted = VALUES(deleted),
  create_time = VALUES(create_time),
  update_time = VALUES(update_time);
INSERT INTO activity (id, title, type_id, organizer_id, start_time, end_time, location, recruit_number, current_number, description, requirement, cover_image, status, deleted, create_time, update_time) VALUES
(1, '校园迎新志愿服务', 1, 2, '2026-09-01 08:00:00', '2026-09-01 17:00:00', '广东海洋大学湖光校区南门及报到大厅', 60, 4, '协助新生完成报到指引、行李搬运、路线咨询及校园介绍等工作。分上午班（8:00-12:30）和下午班（12:30-17:00）。', '责任心强，熟悉校园路线，能够按时到岗。需提前一天参加岗前培训。', NULL, '报名中', 0, '2026-05-06 23:10:08', '2026-05-07 14:34:01'),
(2, '霞山观海长廊文明宣传活动', 2, 2, '2026-05-18 09:00:00', '2026-05-18 12:00:00', '湛江市霞山区观海长廊', 30, 3, '面向市民及游客开展文明出行、垃圾分类和反诈知识宣传，发放宣传手册，设置互动问答小游戏。', '普通话流利，具备基本沟通能力，有耐心。需自备遮阳帽。', NULL, '报名中', 0, '2026-05-06 23:10:08', '2026-05-07 14:34:01'),
(3, '滨湖公园环保清洁行动', 3, 2, '2026-04-22 08:30:00', '2026-04-22 11:30:00', '湛江市赤坎区滨湖公园南岸绿道', 40, 5, '世界地球日主题志愿服务，开展湖岸垃圾清理、分类回收和水质观察记录，同时向游园市民宣传环保知识。', '自备水杯，穿着便于户外活动的服装。提供垃圾钳和垃圾袋。', NULL, '已结束', 0, '2026-05-06 23:10:08', '2026-05-07 14:34:01'),
(4, '周末公益支教课堂', 4, 2, '2026-05-24 14:00:00', '2026-05-24 17:30:00', '湛江市麻章区青苗公益课堂（麻章镇文化站内）', 20, 4, '为麻章区周边社区儿童提供课业辅导、阅读陪伴和趣味科学实验拓展。每次活动前有30分钟教学培训。', '有耐心，报名后需参加课前培训。有家教或支教经验者优先。', NULL, '报名中', 0, '2026-05-06 23:10:08', '2026-05-07 14:34:01'),
(5, '校园马拉松赛事服务', 5, 2, '2026-06-06 06:30:00', '2026-06-06 12:30:00', '广东海洋大学湖光校区体育场及环校赛道', 80, 5, '承担赛事检录、补给发放、路线引导、秩序维护及终点计时协助等服务。分设多个岗位：检录组、补给站组、引导组、医疗协助组。', '身体健康，能够早起并完成连续服务。有赛事志愿服务经验者优先。', NULL, '筹备中', 0, '2026-05-06 23:10:08', '2026-05-07 14:34:01'),
(6, '寸金敬老院陪伴服务', 6, 2, '2026-03-15 09:00:00', '2026-03-15 11:30:00', '湛江市赤坎区寸金街道寸金敬老院', 25, 3, '开展文艺陪伴、卫生整理、智能手机使用辅导等志愿服务。可自备小节目（唱歌、朗诵等）。', '尊重老人，沟通耐心，有文艺特长者优先。', NULL, '已结束', 0, '2026-05-06 23:10:08', '2026-05-07 14:34:01'),
(7, '南国热带花园生态科普志愿行', 3, 2, '2026-04-12 09:00:00', '2026-04-12 16:00:00', '湛江市开发区南国热带花园', 35, 4, '协助花园管理处进行植物标识牌更新、游客引导及生态科普讲解。现场有专业人员指导培训。', '对植物知识有兴趣，善于表达，能够全天参与。', NULL, '已结束', 0, '2026-05-06 23:10:08', '2026-05-07 14:34:01'),
(8, '金沙湾沙滩清洁志愿行动', 3, 2, '2026-06-08 08:00:00', '2026-06-08 11:00:00', '湛江市赤坎区金沙湾海滨浴场', 50, 6, '世界海洋日主题活动，开展沙滩垃圾清理、分类称重记录及海洋保护知识宣传。', '自备防晒用品，穿着适合沙滩活动的服装。', NULL, '报名中', 0, '2026-05-06 23:10:08', '2026-05-07 14:34:01'),
(9, '湖光岩景区文明引导志愿服务', 2, 2, '2026-10-01 09:00:00', '2026-10-02 17:00:00', '湛江市湖光岩风景区', 40, 2, '协助景区工作人员进行游客引导、文明旅游宣传及秩序维护。两天连报优先。', '形象良好，有耐心，能够连续服务。提供午餐和饮用水。', NULL, '报名中', 0, '2026-05-06 23:10:08', '2026-05-07 14:34:01'),
(10, '湛江市博物馆文化传承志愿讲解', 7, 2, '2026-05-15 09:30:00', '2026-05-15 16:00:00', '湛江市赤坎区南方路湛江市博物馆', 20, 3, '担任博物馆临时讲解员，向参观者介绍湛江历史文化和海上丝绸之路相关知识。需提前参加2次培训。', '表达能力强，对历史文化有兴趣，培训考核通过后方可上岗。', NULL, '报名中', 0, '2026-05-06 23:10:08', '2026-05-07 14:34:01'),
(11, '寸金桥公园文明劝导志愿服务', 2, 2, '2026-05-25 08:30:00', '2026-05-25 11:30:00', '湛江市赤坎区寸金桥公园', 25, 2, '在公园内开展文明劝导、垃圾分类指引及公园设施维护协助。', '有责任心，善于沟通。', NULL, '报名中', 0, '2026-05-06 23:10:08', '2026-05-07 14:34:01'),
(12, '湛江西站春运志愿服务（暑期演练）', 2, 2, '2026-07-15 09:00:00', '2026-07-15 17:00:00', '湛江市麻章区湛江西站', 50, 1, '暑期客流高峰期协助车站进行旅客引导、购票咨询及秩序维护。分上午班和下午班。', '吃苦耐劳，应变能力强。需参加岗前培训。', NULL, '筹备中', 0, '2026-05-06 23:10:08', '2026-05-07 14:34:01'),
(13, '湛江海滨公园环保宣传集市', 3, 2, '2026-06-05 14:00:00', '2026-06-05 17:30:00', '湛江市霞山区海滨公园', 30, 2, '世界环境日主题集市，设置环保手工体验、旧物交换、低碳生活展示等互动摊位。', '有创意，动手能力强，能够协助摊位运营。', NULL, '报名中', 0, '2026-05-06 23:10:08', '2026-05-07 14:34:01')
ON DUPLICATE KEY UPDATE
  title = VALUES(title),
  type_id = VALUES(type_id),
  organizer_id = VALUES(organizer_id),
  start_time = VALUES(start_time),
  end_time = VALUES(end_time),
  location = VALUES(location),
  recruit_number = VALUES(recruit_number),
  current_number = VALUES(current_number),
  description = VALUES(description),
  requirement = VALUES(requirement),
  cover_image = VALUES(cover_image),
  status = VALUES(status),
  deleted = VALUES(deleted),
  create_time = VALUES(create_time),
  update_time = VALUES(update_time);
UPDATE activity SET
  longitude = CASE id
    WHEN 1 THEN 110.305916 WHEN 2 THEN 110.410200 WHEN 3 THEN 110.374600 WHEN 4 THEN 110.331300
    WHEN 5 THEN 110.307200 WHEN 6 THEN 110.362200 WHEN 7 THEN 110.383500 WHEN 8 THEN 110.387900
    WHEN 9 THEN 110.286800 WHEN 10 THEN 110.361800 WHEN 11 THEN 110.360700 WHEN 12 THEN 110.235500
    WHEN 13 THEN 110.411300 ELSE longitude END,
  latitude = CASE id
    WHEN 1 THEN 21.151600 WHEN 2 THEN 21.204900 WHEN 3 THEN 21.280300 WHEN 4 THEN 21.262700
    WHEN 5 THEN 21.149800 WHEN 6 THEN 21.273100 WHEN 7 THEN 21.231600 WHEN 8 THEN 21.275800
    WHEN 9 THEN 21.148900 WHEN 10 THEN 21.273900 WHEN 11 THEN 21.272800 WHEN 12 THEN 21.263500
    WHEN 13 THEN 21.205600 ELSE latitude END,
  checkin_start_time = DATE_SUB(start_time, INTERVAL 30 MINUTE),
  checkin_end_time = DATE_ADD(start_time, INTERVAL 30 MINUTE),
  checkout_start_time = DATE_SUB(end_time, INTERVAL 30 MINUTE),
  checkout_end_time = DATE_ADD(end_time, INTERVAL 30 MINUTE),
  qrcode_token = CONCAT('ACT-', id, '-', DATE_FORMAT(COALESCE(start_time, create_time, NOW()), '%Y%m%d%H%i%s')),
  skill_required = CASE id
    WHEN 1 THEN '路线引导、沟通表达、行李搬运'
    WHEN 2 THEN '宣传讲解、沟通表达、秩序维护'
    WHEN 3 THEN '环保分类、户外协作、记录整理'
    WHEN 4 THEN '教学辅导、阅读陪伴、科学实验'
    WHEN 5 THEN '赛事服务、路线引导、应急协助'
    WHEN 6 THEN '耐心陪伴、文艺表演、手机辅导'
    WHEN 7 THEN '植物科普、游客讲解、标识整理'
    WHEN 8 THEN '海洋保护、垃圾分类、数据记录'
    WHEN 9 THEN '游客引导、文明宣传、秩序维护'
    WHEN 10 THEN '文化讲解、表达能力、历史知识'
    WHEN 11 THEN '文明劝导、垃圾分类、沟通表达'
    WHEN 12 THEN '旅客引导、应变能力、秩序维护'
    WHEN 13 THEN '环保宣传、手工创意、摊位运营'
    ELSE skill_required END,
  ai_tags = CASE id
    WHEN 1 THEN '迎新,校园服务,路线指引'
    WHEN 2 THEN '文明宣传,社区服务,反诈宣传'
    WHEN 3 THEN '环保公益,垃圾分类,地球日'
    WHEN 4 THEN '支教助学,课业辅导,阅读陪伴'
    WHEN 5 THEN '赛事服务,马拉松,秩序维护'
    WHEN 6 THEN '关爱老人,陪伴服务,文艺互动'
    WHEN 7 THEN '生态科普,环保公益,游客讲解'
    WHEN 8 THEN '海洋保护,沙滩清洁,垃圾分类'
    WHEN 9 THEN '文明旅游,景区服务,游客引导'
    WHEN 10 THEN '文化传承,博物馆,志愿讲解'
    WHEN 11 THEN '文明劝导,公园服务,垃圾分类'
    WHEN 12 THEN '车站服务,旅客引导,暑期志愿'
    WHEN 13 THEN '世界环境日,环保集市,低碳生活'
    ELSE ai_tags END,
  ai_summary = CASE id
    WHEN 1 THEN '面向新生提供报到指引、行李搬运和校园介绍，是展示校园温度的重要志愿服务。'
    WHEN 2 THEN '通过文明出行、垃圾分类和反诈宣传，提升市民游客公共文明意识。'
    WHEN 3 THEN '结合世界地球日开展湖岸清洁与环保宣传，让志愿者在行动中守护城市生态。'
    WHEN 4 THEN '为社区儿童提供课业辅导和阅读陪伴，适合有耐心、愿意教学的同学参与。'
    WHEN 5 THEN '服务校园马拉松赛事运行，岗位多样，能锻炼协作、引导和应急支持能力。'
    WHEN 6 THEN '走进敬老院开展陪伴、整理和智能手机辅导，用耐心与才艺传递关怀。'
    WHEN 7 THEN '协助生态科普讲解和植物标识更新，在自然场景中传播环保理念。'
    WHEN 8 THEN '以世界海洋日为主题开展沙滩清洁和海洋保护宣传，兼具公益性与科普性。'
    WHEN 9 THEN '在湖光岩景区开展文明引导和秩序维护，助力假期游客服务保障。'
    WHEN 10 THEN '参与博物馆志愿讲解，传播湛江历史文化与海上丝绸之路知识。'
    WHEN 11 THEN '在寸金桥公园开展文明劝导和设施维护协助，营造整洁有序公共空间。'
    WHEN 12 THEN '面向暑期客流高峰开展车站引导和咨询服务，锻炼现场应变与服务意识。'
    WHEN 13 THEN '通过环保手工、旧物交换和低碳展示，让环保理念以集市形式走近市民。'
    ELSE ai_summary END,
  cover_image = CASE type_id
    WHEN 1 THEN 'https://images.unsplash.com/photo-1523050854058-8df90110c9f1?auto=format&fit=crop&w=900&q=80'
    WHEN 2 THEN 'https://images.unsplash.com/photo-1559027615-cd4628902d4a?auto=format&fit=crop&w=900&q=80'
    WHEN 3 THEN 'https://images.unsplash.com/photo-1532996122724-e3c354a0b15b?auto=format&fit=crop&w=900&q=80'
    WHEN 4 THEN 'https://images.unsplash.com/photo-1509062522246-3755977927d7?auto=format&fit=crop&w=900&q=80'
    WHEN 5 THEN 'https://images.unsplash.com/photo-1540575467063-178a50c2df87?auto=format&fit=crop&w=900&q=80'
    WHEN 6 THEN 'https://images.unsplash.com/photo-1513159446162-54eb8bdaa79b?auto=format&fit=crop&w=900&q=80'
    WHEN 7 THEN 'https://images.unsplash.com/photo-1566127992631-137a642a90f4?auto=format&fit=crop&w=900&q=80'
    ELSE 'https://images.unsplash.com/photo-1469571486292-0ba58a3f068b?auto=format&fit=crop&w=900&q=80' END;

INSERT INTO signup (id, activity_id, student_id, audit_status, audit_remark, create_time, audit_time) VALUES
(1, 1, 3, 'approved', '欢迎参加迎新志愿服务，请提前十分钟集合。', '2026-05-01 09:10:00', '2026-05-01 10:00:00'),
(2, 1, 4, 'approved', '审核通过，请参加岗前培训。', '2026-05-01 09:20:00', '2026-05-01 10:05:00'),
(3, 1, 8, 'approved', '审核通过。', '2026-05-02 10:15:00', '2026-05-02 11:00:00'),
(4, 1, 12, 'approved', '请准时集合，穿校服志愿者马甲。', '2026-05-02 14:30:00', '2026-05-02 16:00:00'),
(5, 2, 3, 'pending', NULL, '2026-05-05 11:30:00', NULL),
(6, 2, 5, 'approved', '审核通过，请自带防晒用品。', '2026-05-06 09:40:00', '2026-05-06 10:30:00'),
(7, 2, 9, 'pending', NULL, '2026-05-06 15:20:00', NULL),
(8, 3, 3, 'approved', '请携带手套并准时集合。', '2026-04-10 14:20:00', '2026-04-10 16:00:00'),
(9, 3, 5, 'approved', '审核通过。', '2026-04-11 08:40:00', '2026-04-11 09:30:00'),
(10, 3, 7, 'approved', '审核通过，穿运动鞋便于户外活动。', '2026-04-11 10:10:00', '2026-04-11 11:00:00'),
(11, 3, 10, 'approved', '欢迎参加，现场有培训指导。', '2026-04-12 09:00:00', '2026-04-12 10:00:00'),
(12, 6, 4, 'approved', '审核通过。', '2026-03-05 18:10:00', '2026-03-06 09:00:00'),
(13, 6, 6, 'approved', '请准备一个小节目与老人互动。', '2026-03-06 10:20:00', '2026-03-06 14:00:00'),
(14, 6, 11, 'approved', '审核通过。', '2026-03-07 08:30:00', '2026-03-07 09:30:00'),
(15, 7, 6, 'approved', '审核通过，全天参与请自备午餐。', '2026-04-05 12:00:00', '2026-04-05 14:00:00'),
(16, 7, 8, 'approved', '欢迎参加生态科普活动。', '2026-04-06 10:30:00', '2026-04-06 11:30:00'),
(17, 7, 13, 'approved', '审核通过。', '2026-04-06 15:00:00', '2026-04-06 16:30:00'),
(18, 8, 3, 'approved', '请穿沙滩鞋，做好防晒准备。', '2026-05-20 09:00:00', '2026-05-20 10:00:00'),
(19, 8, 10, 'approved', '审核通过。', '2026-05-21 11:00:00', '2026-05-21 12:00:00'),
(20, 8, 14, 'pending', NULL, '2026-05-22 14:30:00', NULL),
(21, 4, 5, 'approved', '有家教经验优先，请参加课前培训。', '2026-05-10 08:00:00', '2026-05-10 09:00:00'),
(22, 4, 9, 'approved', '审核通过。', '2026-05-11 15:00:00', '2026-05-11 16:00:00'),
(23, 4, 12, 'pending', NULL, '2026-05-12 10:00:00', NULL),
(24, 5, 7, 'approved', '审核通过，请确认能早起。', '2026-05-20 09:30:00', '2026-05-20 10:30:00'),
(25, 5, 13, 'approved', '审核通过。', '2026-05-21 14:00:00', '2026-05-21 15:00:00'),
(26, 5, 15, 'pending', NULL, '2026-05-22 16:00:00', NULL),
(27, 10, 8, 'approved', '培训考核通过，感谢参与。', '2026-05-01 09:00:00', '2026-05-03 17:00:00'),
(28, 10, 11, 'pending', NULL, '2026-05-02 10:00:00', NULL),
(29, 11, 3, 'approved', '审核通过。', '2026-05-10 08:30:00', '2026-05-10 09:30:00'),
(30, 13, 6, 'approved', '欢迎参加创意摊位活动。', '2026-05-25 10:00:00', '2026-05-25 11:00:00')
ON DUPLICATE KEY UPDATE
  audit_status = VALUES(audit_status),
  audit_remark = VALUES(audit_remark),
  create_time = VALUES(create_time),
  audit_time = VALUES(audit_time);
DELETE FROM attendance;
INSERT INTO attendance (id, signup_id, activity_id, student_id, checkin_time, checkout_time, checkin_status, checkout_status, service_minutes, service_hours, confirm_status, remark, create_time, update_time) VALUES
(1, 8, 3, 3, '2026-04-22 08:25:00', '2026-04-22 11:35:00', 'checked', 'checked', 190, 3.17, 'confirmed', '', '2026-04-22 08:25:00', '2026-04-22 11:35:00'),
(2, 9, 3, 5, '2026-04-22 08:30:00', '2026-04-22 11:30:00', 'checked', 'checked', 180, 3.00, 'confirmed', '', '2026-04-22 08:30:00', '2026-04-22 11:30:00'),
(3, 10, 3, 7, '2026-04-22 08:28:00', '2026-04-22 11:25:00', 'checked', 'checked', 177, 2.95, 'confirmed', '', '2026-04-22 08:28:00', '2026-04-22 11:25:00'),
(4, 11, 3, 10, '2026-04-22 08:35:00', '2026-04-22 11:20:00', 'checked', 'checked', 165, 2.75, 'confirmed', '提前离场报备', '2026-04-22 08:35:00', '2026-04-22 11:20:00'),
(5, 12, 6, 4, '2026-03-15 08:55:00', '2026-03-15 11:35:00', 'checked', 'checked', 160, 2.67, 'confirmed', '', '2026-03-15 08:55:00', '2026-03-15 11:35:00'),
(6, 13, 6, 6, '2026-03-15 09:00:00', '2026-03-15 11:30:00', 'checked', 'checked', 150, 2.50, 'confirmed', '表演了诗朗诵节目', '2026-03-15 09:00:00', '2026-03-15 11:30:00'),
(7, 14, 6, 11, '2026-03-15 09:05:00', '2026-03-15 11:30:00', 'checked', 'checked', 145, 2.42, 'confirmed', '', '2026-03-15 09:05:00', '2026-03-15 11:30:00'),
(8, 15, 7, 6, '2026-04-12 08:50:00', '2026-04-12 16:10:00', 'checked', 'checked', 440, 7.33, 'confirmed', '', '2026-04-12 08:50:00', '2026-04-12 16:10:00'),
(9, 16, 7, 8, '2026-04-12 09:00:00', '2026-04-12 16:00:00', 'checked', 'checked', 420, 7.00, 'confirmed', '', '2026-04-12 09:00:00', '2026-04-12 16:00:00'),
(10, 17, 7, 13, '2026-04-12 08:55:00', '2026-04-12 15:55:00', 'checked', 'checked', 420, 7.00, 'confirmed', '', '2026-04-12 08:55:00', '2026-04-12 15:55:00')
ON DUPLICATE KEY UPDATE
  checkin_time = VALUES(checkin_time),
  checkout_time = VALUES(checkout_time),
  checkin_status = VALUES(checkin_status),
  checkout_status = VALUES(checkout_status),
  service_minutes = VALUES(service_minutes),
  service_hours = VALUES(service_hours),
  confirm_status = VALUES(confirm_status),
  remark = VALUES(remark),
  update_time = VALUES(update_time);
INSERT INTO feedback (id, activity_id, student_id, score, content, create_time) VALUES
(1, 3, 3, 5, '活动组织有序，环保行动很有意义，滨湖公园的环境明显改善了。', '2026-04-22 20:00:00'),
(2, 3, 5, 5, '希望以后能有更多类似的公益活动，大家一起为湛江环境出力。', '2026-04-22 20:30:00'),
(3, 3, 7, 4, '清理垃圾的过程虽然辛苦但很有成就感，建议增加垃圾分类知识讲解环节。', '2026-04-22 21:00:00'),
(4, 6, 4, 4, '陪伴老人很有收获，后续可以增加才艺互动环节，老人们很喜欢唱歌。', '2026-03-15 18:10:00'),
(5, 6, 6, 5, '敬老院环境很好，老人们特别开心，活动组织得很温馨。', '2026-03-15 18:45:00'),
(6, 6, 11, 5, '非常有意义的活动，学会了如何耐心与老人沟通，希望每月都能开展。', '2026-03-15 19:20:00'),
(7, 7, 6, 5, '南国热带花园很漂亮，科普讲解让我学到了很多植物知识。', '2026-04-12 17:30:00'),
(8, 7, 8, 4, '活动内容充实，但天气较热，建议调整时间或提供更多饮用水。', '2026-04-12 18:00:00'),
(9, 7, 13, 5, '非常有意义的一天，游客对我们的科普讲解反响很好。', '2026-04-12 18:40:00')
ON DUPLICATE KEY UPDATE
  score = VALUES(score),
  content = VALUES(content),
  create_time = VALUES(create_time);
INSERT INTO notice (id, title, content, status, creator_id, create_time, update_time) VALUES
(1, '平台试运行通知', '高校志愿者服务平台已进入试运行阶段，学生可浏览活动并在线报名，负责人可发布活动并审核报名。', 'published', 1, '2026-05-06 23:10:08', '2026-05-07 14:34:01'),
(2, '志愿服务时长确认说明', '已完成活动的同学请及时提交签到签退记录，服务时长由活动负责人审核确认后计入个人统计。', 'published', 1, '2026-05-06 23:10:08', '2026-05-07 14:34:01'),
(3, '文明志愿服务倡议', '请各位志愿者遵守活动纪律，按时到岗，展现良好精神风貌。湛江是我们共同的家园，文明志愿从我做起。', 'published', 2, '2026-05-06 23:10:08', '2026-05-07 14:34:01'),
(4, '关于2026年暑期志愿服务项目征集通知', '现面向全校征集2026年暑期志愿服务项目方案，内容包括社区服务、环保公益、支教助学等方向，截止日期6月20日。', 'published', 2, '2026-05-10 08:30:00', '2026-05-10 08:30:00'),
(5, '志愿者岗前培训通知', '请所有报名迎新志愿服务的同学于8月28日下午2:30在第二教学楼B201参加岗前培训，未参加培训者取消报名资格。', 'published', 2, '2026-05-15 14:00:00', '2026-05-15 14:00:00')
ON DUPLICATE KEY UPDATE
  title = VALUES(title),
  content = VALUES(content),
  status = VALUES(status),
  creator_id = VALUES(creator_id),
  create_time = VALUES(create_time),
  update_time = VALUES(update_time);
INSERT INTO operation_log (id, user_id, operation, module, operation_time, ip_address) VALUES
(1, 1, '初始化数据库脚本', 'database', '2026-05-07 14:34:01', '127.0.0.1'),
(2, 2, '发布演示活动数据', 'activity', '2026-05-07 14:34:01', '127.0.0.1'),
(3, 1, '添加活动类型：文化传承、应急救援', 'activity_type', '2026-05-08 09:15:00', '192.168.1.100'),
(4, 2, '发布活动：南国热带花园生态科普志愿行', 'activity', '2026-05-08 10:30:00', '192.168.1.101'),
(5, 2, '发布活动：金沙湾沙滩清洁志愿行动', 'activity', '2026-05-09 14:00:00', '192.168.1.101'),
(6, 2, '审核报名申请ID：15至17', 'signup', '2026-05-09 16:30:00', '192.168.1.101'),
(7, 1, '发布平台试运行公告', 'notice', '2026-05-10 08:00:00', '192.168.1.100'),
(8, 4, '学生报名活动：金沙湾沙滩清洁志愿行动', 'signup', '2026-05-20 09:00:00', '172.16.0.10'),
(9, 2, '审核报名申请ID：18', 'signup', '2026-05-20 10:00:00', '192.168.1.101'),
(10, 3, '提交活动评价：滨湖公园环保清洁行动', 'feedback', '2026-04-22 20:00:00', '172.16.0.5')
ON DUPLICATE KEY UPDATE
  user_id = VALUES(user_id),
  operation = VALUES(operation),
  module = VALUES(module),
  operation_time = VALUES(operation_time),
  ip_address = VALUES(ip_address);
