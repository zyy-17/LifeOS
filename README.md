# LifeOS — 个人效率与生活管理系统（V1.0）

> 让时间有方向，让成长看得见。

LifeOS V1.0 是面向 Windows 桌面浏览器的前后端分离个人效率与生活管理系统（软件工程课程设计基线版本），整合了 **目标拆解、任务与月历、行前/备考必带清单与 `.ics` 系统日历导出、番茄专注后端状态机、习惯打卡、Tiptap 富文本日记、ECharts 真实数据洞察** 与 **后端匿名游客原地转正** 完整闭环。

## 技术栈

- **后端**：Java 21/25（目标字节码 `--release 21`）、Spring Boot 3.5、Spring Security、MyBatis-Plus 3.5、MySQL 8、Flyway、JJWT、Jsoup、SpringDoc OpenAPI、JUnit 5 + H2
- **前端**：Vue 3、TypeScript、Vite、Element Plus（现代极简主题定制）、Tailwind CSS、Pinia、Axios、Tiptap、ECharts、Day.js、Lucide Icons

## 环境要求

- JDK 21 或 JDK 25
- Maven 3.9+
- Node.js 20+ 与 pnpm（或 npm）
- MySQL 8.0（本地开发默认）

## 快速启动

### 1. 创建数据库（MySQL 8）
```sql
CREATE DATABASE IF NOT EXISTS lifeos CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### 2. 配置本地数据库密码（不提交 Git）
复制 `backend/src/main/resources/application-local.yml.example` 为 `backend/src/main/resources/application-local.yml`，填入你的 MySQL 用户名、密码与 D 盘头像上传目录。

### 3. 启动后端（端口 8080）
```powershell
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=local
```
> **免配置快速体验模式（无需 MySQL）**：也可运行 `mvn spring-boot:run -Dspring-boot.run.profiles=local-h2`，将使用 D 盘嵌入式文件数据库直接启动。

后端启动后可访问 Swagger 接口文档：`http://localhost:8080/swagger-ui.html`

### 4. 启动前端（端口 5173）
```powershell
cd frontend
pnpm install
pnpm dev
```
浏览器打开 `http://localhost:5173` 即可使用（支持注册账号或点击「一键游客体验」试用后原地转正）。

## 自动化测试与构建

```powershell
# 后端全套集成测试（覆盖 TC-01 ~ TC-08，内置 H2 内存库不污染开发库）
cd backend
mvn test

# 前端类型检查与生产构建
cd frontend
pnpm run type-check
pnpm run build
```

## 目录结构与小组分工指引

- `backend/src/main/java/com/lifeos/`
  - `auth/` & `user/` & `dashboard/`：认证、游客转正、资料头像、JSON 导出与首页聚合
  - `task/` & `focus/`：任务分类、月历、必带清单/模板、`.ics` 导出与番茄专注状态机
  - `goal/` & `habit/`：长期目标阶段自动进度与习惯每日防重打卡
  - `journal/` & `insight/`：Tiptap 富文本日记（Jsoup 防 XSS）与四维真实统计
- `frontend/src/views/`：按功能域划分的 10 个核心桌面页面
- `LifeOS_V1.0_软件需求与系统设计说明书.docx`：完整软件需求规格、ER 模型与接口设计文档
