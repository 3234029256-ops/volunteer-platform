# 高校志愿者服务平台前端

本目录是高校志愿者服务平台的前端工程，基于 Vue 3、Vite、Element Plus、Pinia、Vue Router、Axios 实现。

## 1. 环境要求

- Node.js：建议 18.x 或以上
- npm：建议 9.x 或以上
- 后端服务：默认访问 `/api`，开发环境可通过 Vite 代理转发到后端

## 2. 目录说明

```text
volunteer-platform-frontend
├─ public/                 静态资源
├─ src/
│  ├─ api/                 接口请求封装
│  ├─ assets/              全局样式与资源
│  ├─ components/          公共组件
│  ├─ layouts/             页面布局
│  ├─ router/              路由配置
│  ├─ store/               Pinia 状态管理
│  ├─ utils/               工具方法与演示数据
│  └─ views/               页面视图
├─ .env.development        开发环境变量
├─ package.json            依赖与脚本配置
└─ vite.config.js          Vite 配置
```

## 3. 安装依赖

在当前目录执行：

```bash
npm install
```

如果已经存在 `node_modules`，可直接跳过该步骤。

## 4. 启动开发服务

```bash
npm run dev
```

启动后浏览器访问 Vite 输出的地址，通常是：

```text
http://localhost:5173
```

## 5. 后端接口地址配置

开发环境接口基础地址在 `.env.development` 中配置：

```env
VITE_API_BASE=/api
```

前端接口请求会访问 `/api/user/login`、`/api/activity/list` 等地址。

如果后端运行在：

```text
http://localhost:8081/api
```

通常需要在 `vite.config.js` 中配置代理，将 `/api` 转发到 `http://localhost:8081`。

示例：

```js
server: {
  proxy: {
    '/api': {
      target: 'http://localhost:8081',
      changeOrigin: true,
    },
  },
}
```

如果你不使用代理，也可以把 `.env.development` 改为完整后端地址：

```env
VITE_API_BASE=http://localhost:8081/api
```

## 6. 登录账号

后端默认初始化了以下账号，密码均为：

```text
123456
```

| 账号 | 角色 | 说明 |
| --- | --- | --- |
| admin | admin | 管理员 |
| organizer | organizer | 活动负责人 |
| student | student | 学生 |

登录页面也保留了本地演示登录按钮，在后端未启动时可用于查看页面效果。

## 7. 常用命令

### 开发运行

```bash
npm run dev
```

### 生产构建

```bash
npm run build
```

构建产物默认输出到：

```text
dist/
```

### 本地预览构建结果

```bash
npm run preview
```

## 8. 前后端联调步骤

1. 先启动 MySQL。
2. 启动后端服务：进入 `volunteer-platform-backend` 执行 `mvn spring-boot:run`。
3. 启动前端服务：进入 `volunteer-platform-frontend` 执行 `npm run dev`。
4. 浏览器访问 `http://localhost:5173`。
5. 使用默认账号登录测试。

## 9. 主要功能页面

- 首页
- 登录 / 注册
- 活动列表
- 活动详情
- 学生个人中心
- 我的报名
- 负责人工作台
- 活动发布 / 编辑
- 报名审核
- 签到管理
- 管理员仪表盘

## 10. 常见问题

### 请求接口 404

检查后端是否启动，并确认接口基础路径是否为：

```text
http://localhost:8081/api
```

### 浏览器跨域错误

优先使用 Vite 代理；或检查后端 `application.yml` 中的：

```yaml
app:
  cors-origin: http://localhost:5173
```

### 登录后跳回登录页

检查后端是否正确返回：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "token": "...",
    "user": {}
  }
}
```

前端会把 `token` 写入本地存储，并在后续请求中通过 `Authorization: Bearer <token>` 发送给后端。
