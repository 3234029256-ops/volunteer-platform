# 高校志愿者服务平台后端

本目录是高校志愿者服务平台的后端工程，基于 Spring Boot、Spring MVC、MyBatis Plus、MySQL 实现，提供用户、活动、报名、签到、评价、公告、统计等 REST API。

## 1. 环境要求

- JDK：Java 8 或以上
- Maven：3.6 或以上
- MySQL：5.7 或 8.x
- 默认服务端口：`8081`
- 默认接口前缀：`/api`

## 2. 技术栈

- Spring Boot 2.7.18
- Spring MVC
- MyBatis Plus 3.5.5
- MySQL Connector/J 8.0.33
- Lombok
- BCrypt 密码加密
- 简易 JWT Token 认证

## 3. 目录说明

```text
volunteer-platform-backend
├─ pom.xml
└─ src/main
   ├─ java/com/example/volunteer
   │  ├─ VolunteerApplication.java     启动类
   │  ├─ common/                       统一返回、业务异常、角色常量
   │  ├─ config/                       跨域、JWT、异常处理、MyBatis Plus 配置
   │  ├─ controller/                   REST 接口控制器
   │  ├─ entity/                       数据库实体类
   │  ├─ mapper/                       MyBatis Plus Mapper
   │  └─ service/                      业务逻辑
   └─ resources
      ├─ application.yml               应用配置
      └─ schema.sql                    建表与基础数据脚本
```

## 4. 数据库配置

后端数据库配置在：

```text
src/main/resources/application.yml
```

默认配置：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/volunteer_platform?createDatabaseIfNotExist=true&useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false
    username: root
    password: root
```

如果你的 MySQL 用户名或密码不同，请修改：

```yaml
username: 你的用户名
password: 你的密码
```

项目启动时会执行：

```text
src/main/resources/schema.sql
```

该脚本会创建数据库表，并初始化活动类型数据。

## 5. 启动后端

进入后端目录：

```bash
cd e:\Cursor\高校志愿者服务平台\volunteer-platform-backend
```

启动：

```bash
mvn spring-boot:run
```

启动成功后，接口地址为：

```text
http://localhost:8081/api
```

例如登录接口：

```text
POST http://localhost:8081/api/user/login
```

## 6. 编译打包

### 编译检查

```bash
mvn -DskipTests compile
```

### 打包

```bash
mvn -DskipTests package
```

打包产物位于：

```text
target/volunteer-platform-backend-0.1.0.jar
```

### 运行 jar 包

```bash
java -jar target/volunteer-platform-backend-0.1.0.jar
```

## 7. 默认账号

项目启动后会自动初始化以下账号，密码均为：

```text
123456
```

| 账号 | 角色 | 说明 |
| --- | --- | --- |
| admin | admin | 系统管理员 |
| organizer | organizer | 活动负责人 |
| student | student | 演示学生 |

## 8. 统一返回格式

所有普通业务接口返回格式为：

```json
{
  "code": 0,
  "message": "success",
  "data": {}
}
```

业务失败示例：

```json
{
  "code": 500,
  "message": "报名人数已满",
  "data": null
}
```

未登录或 Token 无效示例：

```json
{
  "code": 401,
  "message": "请先登录",
  "data": null
}
```

## 9. 认证方式

登录成功后后端返回 `token`：

```json
{
  "token": "...",
  "user": {
    "id": 1,
    "username": "admin",
    "role": "admin"
  }
}
```

后续请求在 Header 中携带：

```text
Authorization: Bearer <token>
```

## 10. 主要接口

### 用户模块

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/user/login` | 登录 |
| POST | `/api/user/register` | 学生注册 |
| GET | `/api/user/info` | 当前用户信息 |
| PUT | `/api/user/update` | 修改用户信息 |
| GET | `/api/user/list` | 用户列表，管理员 |

### 活动模块

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/activity/list` | 活动分页列表 |
| GET | `/api/activity/detail/{id}` | 活动详情 |
| POST | `/api/activity/add` | 发布活动，负责人/管理员 |
| PUT | `/api/activity/update` | 修改活动，负责人/管理员 |
| DELETE | `/api/activity/delete/{id}` | 删除活动，负责人/管理员 |

### 报名模块

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/signup/add` | 学生报名 |
| PUT | `/api/signup/cancel` | 取消报名 |
| GET | `/api/signup/my` | 我的报名 |
| PUT | `/api/signup/audit` | 审核报名 |
| GET | `/api/signup/list/{activityId}` | 活动报名名单 |

### 签到签退模块

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/attendance/checkin` | 签到 |
| POST | `/api/attendance/checkout` | 签退 |
| GET | `/api/attendance/list/{activityId}` | 活动签到列表 |
| PUT | `/api/attendance/confirm` | 确认志愿时长 |

### 公告模块

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/notice/list` | 公告列表 |
| POST | `/api/notice/add` | 新增公告，管理员 |
| PUT | `/api/notice/update` | 修改公告，管理员 |
| DELETE | `/api/notice/delete/{id}` | 删除公告，管理员 |

### 评价模块

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/feedback/add` | 添加评价 |
| GET | `/api/feedback/list/{activityId}` | 活动评价列表 |

### 统计模块

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/stat/overview` | 总览统计 |
| GET | `/api/stat/college-hours` | 学院时长统计 |
| GET | `/api/stat/activity-type` | 活动类型统计 |
| GET | `/api/stat/monthly` | 月度时长统计 |
| GET | `/api/stat/organizer` | 负责人统计 |

### 文件上传

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/upload` | 上传文件 |
| GET | `/api/files/{filename}` | 访问上传文件 |

## 11. 前后端联调

1. 启动 MySQL。
2. 修改 `application.yml` 中的数据库账号密码。
3. 启动后端：

```bash
mvn spring-boot:run
```

4. 启动前端：

```bash
cd e:\Cursor\高校志愿者服务平台\volunteer-platform-frontend
npm run dev
```

5. 浏览器访问：

```text
http://localhost:5173
```

6. 使用默认账号登录测试。

## 12. 常见问题

### 数据库连接失败

检查 MySQL 是否启动，以及 `application.yml` 中的账号密码是否正确。

### 端口被占用

修改 `application.yml`：

```yaml
server:
  port: 8081
```

前端接口代理或环境变量也需要同步调整。

### 跨域问题

后端默认允许：

```yaml
app:
  cors-origin: http://localhost:5173
```

如果前端端口变化，需要同步修改该值。

### 表不存在

确认 `schema.sql` 存在，并且配置为：

```yaml
spring:
  sql:
    init:
      mode: always
      schema-locations: classpath:schema.sql
```
