# 🧭 LifeOS — 个人效率与生活管理系统

<p align="center">
  <b>基于 Spring Boot 3 + Vue 3 + TypeScript + MySQL 8 的全栈个人效率与生活管理平台</b><br/>
  让时间有方向，让成长看得见 · 目标驱动 · 任务规划 · 番茄专注 · 习惯打卡 · 日记复盘 · 数据洞察<br/><br/>
  <a href="https://github.com/zyy-17/LifeOS/releases/latest"><b>📦 下载 Windows 绿色便携版 (Releases)</b></a>
</p>

---

## 📖 目录

- [项目简介](#-项目简介)
- [项目背景](#-项目背景)
- [技术栈](#-技术栈)
- [功能模块](#-功能模块)
- [项目结构](#-项目结构)
- [数据库设计](#-数据库设计)
- [前端设计](#-前端设计)
- [后端 API 接口](#-后端-api-接口)
- [桌面版下载与打包](#-桌面版下载与打包)
- [快速开始](#-快速开始)
- [安全与隐私说明](#-安全与隐私说明)
- [License](#-license)

---

## 📝 项目简介

LifeOS 是一款面向个人用户的**全栈效率与生活管理系统**，以长期目标为牵引，打通「目标拆解 → 任务规划 → 番茄专注 → 习惯打卡 → 每日复盘 → 数据洞察」的完整个人管理闭环：

- 🎯 **长期目标与阶段拆解**：支持多级阶段规划与任务挂载，目标与阶段进度由真实任务完成率自动计算，杜绝虚假进度
- 📋 **任务规划与行前清单**：提供今日 / 逾期 / 未来 / 收集箱多维视图、月历联动、一键逾期顺延、行前/备考必带清单与可复用模板，支持导出标准 `.ics` 日历文件
- ⏱️ **番茄专注状态机**：服务端时间戳驱动的单活跃会话计时器，暂停时长不计入有效专注，刷新页面无损恢复，支持关联具体任务
- 🌱 **习惯养成与打卡**：支持每日 / 工作日 / 自定义周期打卡、数据库级唯一索引防重复、取消打卡、暂停/恢复与连续打卡天数统计
- 📓 **富文本日记与复盘**：按自然日组织结构化复盘（今日记录、今日收获、今日不足、明日计划、心情状态），内置 Tiptap 富文本编辑器与服务端 XSS 清洗
- 📊 **真实数据可视化洞察**：基于真实业务数据实时聚合，提供今日 / 近 7 天 / 近 30 天 / 本月 / 自定义区间四维 ECharts 图表分析
- 🚀 **零门槛游客体验与原地转正**：免注册一键开启完整功能，正式注册升级时原账号 ID 不变、历史数据零丢失
- 🛡️ **账户安全与隐私自主**：BCrypt 密码哈希、JWT + `token_version` 即时吊销、全链路用户数据隔离，支持个人全部数据一键 JSON 导出

---

## 🌍 项目背景

常见的个人效率工具往往聚焦单一场景，导致数据割裂、难以形成长期成长视角，本项目针对以下痛点进行一体化设计：

| 痛点 | LifeOS 解决方案 |
| --- | --- |
| 待办事项琐碎，不清楚任务是否推动长期目标 | 建立「长期目标 → 阶段目标 → 任务」链路，任务状态变更实时驱动目标进度更新 |
| 重要出行或考试前常漏带证件、器材等物品 | 为任务内置轻量「行前 / 备考必带清单」与可深拷贝复用的常用模板，并支持 `.ics` 日历导出 |
| 网页番茄钟刷新即重置，暂停时间混入统计 | 后端持久化专注状态机，基于时间戳差值精准扣除暂停耗时并支持跨刷新恢复 |
| 习惯打卡易重复提交，非打卡日误断连续记录 | 联合唯一索引 `(habit_id, checkin_date)` 防重，按频率规则精确计算连续打卡天数 |
| 多工具并存，缺乏全局视角与真实复盘依据 | Dashboard 首页总览 + Insights 四维 ECharts 洞察，全部指标均源自数据库实时聚合 |
| 新用户体验门槛高，注册后本地试用数据难迁移 | 后端匿名游客账号机制，试用数据直落正式库表，升级为正式账号时零迁移、零丢失 |

---

## 🛠️ 技术栈

### 后端

| 技术 | 版本 | 说明 |
| --- | --- | --- |
| Java | 25 | 编程语言（LTS） |
| Spring Boot | 3.5.3 | 应用核心框架（模块化单体架构） |
| Spring Security | 6.x | 身份认证与无状态接口鉴权 |
| MyBatis-Plus | 3.5.12 | 持久层框架与分页插件（含 JSqlParser） |
| MySQL | 8.0 | 生产/开发主数据库（`utf8mb4`） |
| Flyway | — | 数据库版本化迁移管理 |
| H2 Database | — | 嵌入式本地文件体验模式 & 集成测试内存库（MySQL 兼容模式） |
| JJWT | 0.12.6 | 无状态 JWT 签发与校验（HS256） |
| Jsoup | 1.19.1 | 日记富文本 HTML 白名单防 XSS 清洗 |
| SpringDoc OpenAPI | 2.8.8 | 交互式 Swagger UI 接口文档 |
| JUnit 5 + MockMvc | — | 全链路后端集成测试 |

### 前端

| 技术 | 版本 | 说明 |
| --- | --- | --- |
| Vue | 3.5 | 组合式 API（`<script setup>`） |
| TypeScript | 5.8 | 全量静态类型约束 |
| Vite | 6.2 | 构建与开发服务工具 |
| Vue Router | 4.5 | 路由与认证导航守卫 |
| Pinia | 3.0 | 认证状态与主题状态管理 |
| Element Plus | 2.9 | 基础组件库（自定义现代极简主题 + 深色模式） |
| Tailwind CSS | 3.4 | 原子化布局与样式体系 |
| Tiptap | 2.11 | 所见即所得富文本日记编辑器 |
| ECharts | 5.6 | 多维统计趋势与分布图表 |
| Axios | 1.8 | 统一 HTTP 客户端与拦截器 |
| Day.js & Lucide Icons | — | 日期处理与线性图标集 |

---

## 🧩 功能模块

```
🏠 Dashboard 首页总览
   ├─ 智能问候区        按时段展示问候语、日期与当前账号状态
   ├─ 核心指标卡        今日任务完成率、习惯打卡数、今日有效专注时长、进行中目标数
   ├─ 逾期与必带提醒    独立逾期任务提醒（支持一键顺延至今日）+ 今日未勾选必带物品提示
   └─ 快捷操作闭环      快速新建任务、直接完成习惯打卡、跳转专注与今日日记

📋 Planner 任务与日程规划
   ├─ 任务管理          增删改查、自定义彩色分类、高/中/低优先级、状态流转与多条件分页筛选
   ├─ 目标快捷关联      按长期目标分组选择阶段；选择尚无阶段的长期目标时自动创建「默认阶段」
   ├─ 月历与日视图      按月总览每日任务量与完成度，点击日期查看并管理当日任务
   └─ 行前必带与日历    任务详情抽屉管理必带物品与存放位置提示、一键套用常用模板、导出 RFC 5545 .ics

⏱️ Focus 番茄专注
   ├─ 专注状态机        支持自定义时长、开始 / 暂停 / 继续 / 提前完成（≥60s）/ 放弃
   ├─ 精准计时恢复      基于服务端时间戳计算剩余时长，扣除暂停间隔，刷新页面自动恢复状态
   └─ 专注历史记录      关联任务留痕，自动忽略已取消会话，提供分页历史明细

🎯 Goals 目标管理
   ├─ 长期目标管理      创建、编辑、分类、优先级、起止日期及五态管理（未开始/进行中/已完成/已暂停/已放弃）
   ├─ 阶段目标拆解      为目标添加多个有序阶段目标，支持在阶段内直接新增或管理关联任务
   └─ 实时进度计算      自动排除已取消任务计算完成百分比；存在空阶段时显式提醒，删除目标/阶段不误删任务

🌱 Habits 习惯养成
   ├─ 灵活频率设置      支持每日（DAILY）、工作日（WEEKDAYS）、自定义星期（CUSTOM）与图标配色
   ├─ 防重打卡与撤销    同一习惯同一自然日仅允许一条有效打卡记录，支持当日撤销打卡
   └─ 周期统计与管理    实时计算当前连续天数、累计次数、本周/本月完成率；支持暂停、恢复与软删除

📓 Journal 日常记录与复盘
   ├─ 自然日日记        每日一篇主日记，支持标题、心情状态（5 种）与按月浏览检索
   ├─ 结构化复盘        富文本正文（Tiptap）+ 今日收获 + 今日不足 + 明日计划
   └─ 安全存储          服务端 Jsoup 白名单过滤潜在危险脚本与事件属性

📊 Insights 数据统计与洞察
   ├─ 时间维度切换      今日 / 近 7 天 / 近 30 天 / 本月 / 自定义日期区间（最长 365 天）
   └─ 四维图表看板      任务完成趋势与分类分布、专注时长走势与任务占比、习惯完成率、目标进度总览

👤 Profile 个人中心
   ├─ 个人资料与头像    修改昵称/简介、修改密码、本地头像上传（格式与文件头校验）
   ├─ 偏好与主题        浅色 / 深色 / 跟随系统主题切换，自定义番茄专注与休息默认时长
   └─ 账号与数据自主    游客原地升级正式账号、全量个人业务数据一键导出 JSON、安全退出登录
```

> **核心业务约束**：
> - **目标与任务联动**：一个任务最多关联一个阶段目标；删除目标或阶段时仅解除绑定（`milestone_id = NULL`），保留原任务。
> - **真实数据聚合**：Dashboard 与 Insights 所有统计数字均由后端实时查询数据库聚合生成，无任何静态模拟数据。
> - **严格数据隔离**：所有私有接口均从 Spring Security 上下文提取当前用户身份，禁止信任客户端传入的 `userId`。

---

## 📁 项目结构

```
LifeOS/
│
├── backend/                                      # ☕ Spring Boot 3 后端
│   ├── pom.xml                                   # Maven 依赖与构建配置
│   └── src/
│       ├── main/
│       │   ├── java/com/lifeos/
│       │   │   ├── LifeOsApplication.java        # 应用启动类
│       │   │   ├── auth/                         # 注册、登录、登出、游客创建与原地转正
│       │   │   ├── user/                         # 个人资料、头像上传、偏好设置、JSON 导出
│       │   │   ├── dashboard/                    # 首页实时聚合概览
│       │   │   ├── task/                         # 任务、分类、月历、必带清单/模板、.ics 导出
│       │   │   ├── focus/                        # 番茄专注状态机与历史统计
│       │   │   ├── goal/                         # 长期目标、阶段目标与自动进度计算
│       │   │   ├── habit/                        # 习惯管理、防重打卡与连续天数统计
│       │   │   ├── journal/                      # 每日富文本日记与结构化复盘
│       │   │   ├── insight/                      # 多时间维度真实数据聚合洞察
│       │   │   ├── desktop/                      # 桌面便携模式启动器、单实例探测与系统托盘
│       │   │   ├── security/                     # JWT 签发校验、token_version 拦截与上下文工具
│       │   │   ├── config/                       # Security、MyBatis-Plus、OpenAPI、SPA 转发与静态资源
│       │   │   └── common/                       # 统一响应封装、分页对象、全局异常与图片校验
│       │   └── resources/
│       │       ├── application.yml               # 主配置（支持环境变量覆盖）
│       │       ├── application-desktop.yml       # 桌面绿色便携版配置（内置 H2 + 同级 data/）
│       │       ├── application-local.yml.example # 本地 MySQL 配置模板
│       │       ├── application-local-h2.yml      # 免 MySQL 嵌入式 H2 快速体验配置
│       │       └── db/migration/
│       │           └── V1__init_schema.sql       # Flyway 初始化脚本（12 张核心表）
│       └── test/
│           ├── java/com/lifeos/                  # 全链路集成测试（H2 内存库隔离执行）
│           └── resources/application-test.yml    # 测试环境配置
│
├── frontend/                                     # 🖥️ Vue 3 + TypeScript 前端
│   ├── package.json                              # 依赖与 npm/pnpm 脚本
│   ├── vite.config.ts                            # Vite 构建、依赖预打包与 /api 代理配置
│   ├── tailwind.config.js                        # Tailwind CSS 配置
│   └── src/
│       ├── api/                                  # Axios 实例封装与分模块接口定义
│       ├── stores/                               # Pinia 状态管理（auth / theme）
│       ├── router/                               # 路由定义与登录鉴权守卫
│       ├── types/                                # 完整 TypeScript 接口类型定义
│       ├── styles/                               # 极简视觉主题变量、深色模式与 Tiptap 样式
│       ├── layouts/MainLayout.vue                # 左侧导航 + 顶栏 + 游客转正横幅主布局
│       ├── components/UpgradeGuestDialog.vue     # 游客原地升级正式账号弹窗
│       └── views/                                # 12 个功能视图页面
│           ├── LoginView.vue / RegisterView.vue  # 登录、一键游客体验与注册页
│           ├── DashboardView.vue                 # 首页总览
│           ├── TasksView.vue / CalendarView.vue  # 任务规划、必带清单抽屉与月历视图
│           ├── FocusView.vue                     # 番茄专注工作台
│           ├── GoalsView.vue / GoalDetailView.vue# 目标总览与阶段拆解详情
│           ├── HabitsView.vue                    # 习惯列表与打卡面板
│           ├── JournalView.vue                   # 日记复盘与 Tiptap 富文本编辑器
│           ├── InsightsView.vue                  # 四维 ECharts 数据洞察
│           └── ProfileView.vue                   # 个人资料、主题/专注设置与数据导出
│
├── scripts/                                      # 📦 桌面端一键打包脚本与图标资源
│   ├── build-desktop.ps1                         # Windows jlink + jpackage 一键打包脚本
│   └── assets/                                   # lifeos.ico 与便携版说明模板
│
├── LICENSE                                       # MIT 开源协议
└── README.md
```

---

## 🗄️ 数据库设计

### 数据库：`lifeos`（MySQL 8.0，`utf8mb4`；由 Flyway 自动迁移建表）

### 表结构总览（12 张核心表）

| # | 表名 | 说明 | 核心字段 |
| --- | --- | --- | --- |
| 1 | `users` | 用户表 | `id`, `email`(唯一), `password_hash`, `nickname`, `avatar_url`, `bio`, `is_guest`, `token_version` |
| 2 | `user_settings` | 用户偏好设置表 | `id`, `user_id`(唯一), `theme_mode`, `focus_default_min`, `short_break_min`, `long_break_min` |
| 3 | `task_categories` | 任务分类表 | `id`, `user_id`, `name`, `color`, `is_default`, `sort_order` |
| 4 | `goals` | 长期目标表 | `id`, `user_id`, `title`, `description`, `category`, `start_date`, `target_date`, `status`, `priority` |
| 5 | `goal_milestones` | 阶段目标表 | `id`, `goal_id`, `user_id`, `title`, `description`, `sort_order`, `start_date`, `due_date`, `status` |
| 6 | `tasks` | 任务表 | `id`, `user_id`, `category_id`, `milestone_id`, `title`, `priority`, `status`, `due_date`, `estimated_min`, `completed_at` |
| 7 | `task_checklist_items` | 任务必带清单项表 | `id`, `task_id`, `user_id`, `item_name`, `location_hint`, `is_checked`, `sort_order` |
| 8 | `checklist_templates` | 常用必带模板表 | `id`, `user_id`, `name`, `items_json`, `is_default`, `sort_order` |
| 9 | `focus_records` | 番茄专注记录表 | `id`, `user_id`, `task_id`, `status`, `planned_sec`, `accumulated_sec`, `started_at`, `last_resumed_at`, `paused_at`, `ended_at` |
| 10 | `habits` | 习惯定义表 | `id`, `user_id`, `name`, `category`, `icon`, `color`, `freq_type`, `freq_days`, `daily_target`, `start_date`, `status`, `deleted_at` |
| 11 | `habit_records` | 习惯打卡记录表 | `id`, `habit_id`, `user_id`, `checkin_date`（`(habit_id, checkin_date)` 唯一） |
| 12 | `journals` | 每日日记表 | `id`, `user_id`, `journal_date`（`(user_id, journal_date)` 唯一）, `title`, `content_html`, `gains`, `shortcomings`, `tomorrow_plan`, `mood` |

### 番茄专注状态机

```
                ┌──────────── pause ────────────┐
                ↓                               │
开始 start ──→ RUNNING（计时中） ◄─── resume ── PAUSED（已暂停）
                │                               │
                ├── complete（有效时长 ≥ 60s / 到点自动结算）──→ COMPLETED（有效计入统计）
                └── cancel（放弃）────────────────────────────→ CANCELLED（不计入统计）
```

> 服务端基于 `accumulated_sec + (now - last_resumed_at)` 实时推算已专注时长；若超过 `planned_sec` 仍未手动结束，下次拉取活跃状态时自动封顶结算为 `COMPLETED`。

### 核心关系说明

- **`users → 全部业务表`**：严格一对多归属隔离，所有业务查询强制附加 `user_id = currentUserId`。
- **`goals → goal_milestones → tasks`**：一级目标包含多个阶段，一个阶段可关联多项任务；任务与目标阶段之间为松耦合引用。
- **`tasks → task_checklist_items`**：一个任务可挂载多项必带物品，套用 `checklist_templates` 时深拷贝生成独立明细，修改互不影响。
- **`habits → habit_records`**：通过数据库唯一约束保证同一习惯同一自然日不可重复打卡；软删除习惯保留历史打卡统计。

---

## 🎨 前端设计

### 布局架构

```
┌────────────────────────────────────────────────────────────────────┐
│ 侧边栏（224px） │  顶栏：当前页面 / 游客升级提示条 / 深浅色切换      │
│                 ├──────────────────────────────────────────────────┤
│ 首页总览        │                                                  │
│ 任务规划        │                                                  │
│ 日历视图        │               主内容区（router-view）             │
│ 番茄专注        │       支持右侧详情抽屉（如任务属性与必带清单）     │
│ 目标管理        │                                                  │
│ 习惯养成        │                                                  │
│ 日常日记        │                                                  │
│ 数据洞察        │                                                  │
│ 个人中心        │                                                  │
└─────────────────┴──────────────────────────────────────────────────┘
```

### 技术要点

| 方面 | 实现 |
| --- | --- |
| 路由与守卫 | Vue Router 4，按模块懒加载视图，未认证访问受保护页面自动重定向至 `/login` |
| 状态管理 | Pinia 管理 JWT、用户信息、游客升级状态与主题偏好（`LIGHT` / `DARK` / `SYSTEM`） |
| HTTP 封装 | Axios 统一注入 `Authorization: Bearer <token>`，统一处理业务错误码与 401 失效跳转 |
| 主题体系 | CSS 变量 + Tailwind `dark` 类 + Element Plus 变量覆写，完整适配浅色/深色高可读性 |
| 富文本与图表 | Tiptap 2 定制工具栏（标题/加粗/列表/引用）+ ECharts 5 响应式容器与空状态占位 |
| 代理与预打包 | Vite 开发代理 `/api` 与 `/uploads` 至 `127.0.0.1:8080`，显式预打包核心依赖避免热切换白屏 |

---

## 🔌 后端 API 接口

统一 API 前缀：`/api/v1`；统一响应格式：

```json
{
  "code": 200,
  "message": "success",
  "data": {},
  "timestamp": "2026-12-15T09:00:00+08:00"
}
```

服务启动后可直接访问交互式 Swagger 文档：`http://localhost:8080/swagger-ui.html`

### 认证与账户 `/api/v1/auth` · `/api/v1/users`

| 方法 | 路径 | 说明 | 认证 |
| --- | --- | --- | --- |
| POST | `/api/v1/auth/register` | 邮箱注册正式账号并初始化默认分类与清单模板 | ❌ |
| POST | `/api/v1/auth/login` | 邮箱密码登录，签发 JWT | ❌ |
| POST | `/api/v1/auth/guest` | 创建匿名游客账号并立即签发 JWT | ❌ |
| POST | `/api/v1/auth/guest/upgrade` | 游客账号原地绑定邮箱与密码，无缝升级为正式账号 | ✅ |
| POST | `/api/v1/auth/logout` | 退出登录（递增 `token_version` 即时吊销旧令牌） | ✅ |
| GET / PUT | `/api/v1/users/me` | 获取 / 更新个人资料（昵称、个人简介） | ✅ |
| PUT | `/api/v1/users/me/password` | 修改密码（校验旧密码并吊销历史令牌，签发新令牌） | ✅ |
| POST | `/api/v1/users/me/avatar` | 上传头像（JPG / PNG / WebP，≤ 2MB，文件头校验） | ✅ |
| GET / PUT | `/api/v1/users/me/settings` | 获取 / 更新主题模式与番茄钟默认时长设置 | ✅ |
| GET | `/api/v1/users/me/export` | 导出当前用户全部业务数据（结构化 JSON） | ✅ |

### 首页总览与数据洞察 `/api/v1/dashboard` · `/api/v1/insights`

| 方法 | 路径 | 说明 | 认证 |
| --- | --- | --- | --- |
| GET | `/api/v1/dashboard/overview` | 首页聚合数据（任务、逾期、未勾必带、习惯、专注、进行中目标） | ✅ |
| GET | `/api/v1/insights/summary` | 多时间范围统计聚合（`range=today/7d/30d/month/custom`） | ✅ |

### 任务、分类、清单与日历 `/api/v1/tasks` · `/api/v1/categories` · `/api/v1/checklist-templates`

| 方法 | 路径 | 说明 | 认证 |
| --- | --- | --- | --- |
| GET / POST | `/api/v1/tasks` | 分页筛选任务列表 / 新建任务 | ✅ |
| GET / PUT / DELETE | `/api/v1/tasks/{id}` | 任务详情（含必带清单）/ 更新任务 / 删除任务 | ✅ |
| PATCH | `/api/v1/tasks/{id}/status` | 更新任务状态（联动重算关联目标进度） | ✅ |
| POST | `/api/v1/tasks/overdue/postpone-today` | 一键将所有逾期未完成任务顺延至今日 | ✅ |
| GET | `/api/v1/tasks/calendar` | 按月份聚合每日任务概览（`month=YYYY-MM`） | ✅ |
| GET / POST | `/api/v1/tasks/{id}/checklist` | 查询任务必带清单 / 添加必带项 | ✅ |
| PATCH / DELETE | `/api/v1/tasks/checklist/{itemId}` | 勾选/编辑必带项 / 删除必带项 | ✅ |
| POST | `/api/v1/tasks/{id}/checklist/apply-template/{templateId}` | 深拷贝套用常用必带模板 | ✅ |
| GET | `/api/v1/tasks/{id}/export.ics` | 导出标准 RFC 5545 `.ics` 日历日程文件 | ✅ |
| GET / POST / PUT / DELETE | `/api/v1/categories` | 任务分类增删改查 | ✅ |
| GET / POST / PUT / DELETE | `/api/v1/checklist-templates` | 必带清单模板增删改查 | ✅ |

### 目标、专注、习惯与日记

| 方法 | 路径 | 说明 | 认证 |
| --- | --- | --- | --- |
| GET / POST / PUT / DELETE | `/api/v1/goals` · `/api/v1/goals/{id}` | 长期目标列表、详情（含阶段与自动进度）、增删改 | ✅ |
| POST / PUT / DELETE | `/api/v1/goals/{goalId}/milestones` · `/api/v1/goal-milestones/{id}` | 阶段目标新增、编辑与删除（删除自动解绑任务） | ✅ |
| GET | `/api/v1/focus-records/active` | 获取当前进行中/暂停中的专注会话（支持刷新恢复） | ✅ |
| POST | `/api/v1/focus-records/start` | 开启番茄专注（可关联任务与自定义时长） | ✅ |
| POST | `/api/v1/focus-records/{id}/pause\|resume\|complete\|cancel` | 专注状态流转（暂停 / 继续 / 完成 / 放弃） | ✅ |
| GET | `/api/v1/focus-records` | 分页查询专注历史记录 | ✅ |
| GET / POST / PUT / DELETE | `/api/v1/habits` · `/api/v1/habits/{id}` | 习惯增删改查（删除采用软删除保留历史） | ✅ |
| PATCH | `/api/v1/habits/{id}/status` | 暂停或恢复习惯 | ✅ |
| POST / DELETE / GET | `/api/v1/habits/{id}/check-in` · `/api/v1/habits/{id}/records` | 每日打卡、取消当日打卡、按区间查询打卡记录 | ✅ |
| GET / PUT / DELETE | `/api/v1/journals` · `/api/v1/journals/{date}` | 按月列表、按日期查看、创建/更新与删除每日日记 | ✅ |

---

## 📦 桌面版下载与打包

### 直接下载使用（Windows 10/11 绿色便携版）

无需安装 Java、Node.js 或 MySQL，开箱即用：

1. 前往本仓库 [**Releases 页面**](https://github.com/zyy-17/LifeOS/releases/latest) 下载最新版 `LifeOS-V1.0.1-win-x64-portable.zip`；
2. 解压至任意非系统受保护目录（推荐放在非系统盘，例如 `D:\LifeOS\`）；
3. 双击 `LifeOS.exe` 启动：程序自动无黑框运行并拉起 Edge 独立应用窗口，右下角系统托盘常驻图标（右键支持「打开 LifeOS」「打开数据目录」「优雅退出」）；
4. 所有个人数据、嵌入式 H2 数据库、上传头像与运行日志均保存在同级 `data/` 目录中；老版本升级时先退出旧程序，再将旧目录的 `data/` 复制到新版解压目录即可无损保留全部数据；如需改用外接 MySQL 8，可参考 `config/application-override.yml.example`。

### 从源码自行打包 `.exe`

```powershell
# 在仓库根目录执行（自动完成前端构建、后端测试、精简 JRE 裁剪、LifeOS.exe 与 .zip 生成）
powershell -ExecutionPolicy Bypass -File .\scripts\build-desktop.ps1

# 如需跳过后端测试快速重打
powershell -ExecutionPolicy Bypass -File .\scripts\build-desktop.ps1 -SkipTests
```

构建产物输出在 `release/LifeOS/LifeOS.exe` 与 `release/LifeOS-V1.0.0-win-x64-portable.zip`。

---

## 🚀 快速开始

### 环境要求

- **JDK**：21 或 25
- **Maven**：3.9+
- **Node.js**：20+ 与 **pnpm**（或 npm）
- **MySQL**：8.0（若暂不安装 MySQL，可直接使用内置 H2 文件库模式体验）

### 第一步：初始化数据库与本地配置

1. 在 MySQL 8 中创建空数据库（表结构由 Flyway 在启动时自动初始化）：

```sql
CREATE DATABASE IF NOT EXISTS lifeos CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

2. 复制配置模板 `backend/src/main/resources/application-local.yml.example` 为 `backend/src/main/resources/application-local.yml`（该文件已被 `.gitignore` 忽略，不会提交到版本库），填入本地数据库用户名、密码与头像存储路径。

### 第二步：启动后端（端口 `8080`）

```bash
cd backend
mvn spring-boot:run
```

> **免 MySQL 快速体验模式**：无需配置 MySQL，直接执行以下命令即可使用本地嵌入式 H2 数据库启动：
> ```bash
> cd backend
> mvn spring-boot:run -Dspring-boot.run.profiles=local-h2
> ```

后端启动后可访问 Swagger 接口文档：`http://localhost:8080/swagger-ui.html`

### 第三步：启动前端（端口 `5173`）

```bash
cd frontend
pnpm install
pnpm dev
```

浏览器打开 `http://127.0.0.1:5173`，即可注册新账号或点击 **「一键游客体验」** 立即使用全部功能。

### 第四步：运行自动化测试与生产构建

```bash
# 后端全套集成测试（自动使用独立 H2 内存库，不污染开发数据库）
cd backend
mvn test

# 前端 TypeScript 类型检查与生产打包
cd frontend
pnpm run type-check
pnpm run build
```

---

## 🔒 安全与隐私说明

- **密码加密**：使用 Spring Security `BCryptPasswordEncoder` 加盐哈希存储，绝不明文落库
- **令牌即时吊销**：JWT 携带 `token_version` 声明，每次退出登录或修改密码后服务端递增版本号，`JwtAuthenticationFilter` 逐请求比对校验
- **全链路用户隔离**：所有业务查询与写操作均强制从认证上下文获取当前用户 ID 并校验资源归属，杜绝越权读写
- **富文本 XSS 防护**：日记正文在入库前经 Jsoup 白名单清洗，剔除 `<script>`、内联事件处理器及危险协议链接
- **文件上传校验**：头像上传限制大小（≤ 2MB）并校验文件二进制魔数头（JPG / PNG / WebP），防止伪造扩展名上传
- **敏感配置隔离**：真实数据库凭据与密钥仅存在于被 `.gitignore` 忽略的 `application-local.yml` 或环境变量中
- **数据自主权**：个人日记及全部生活数据仅本人可见，支持在个人中心随时导出完整结构化 JSON 备份

---

## 📄 License

本项目基于 [MIT License](./LICENSE) 开源。
