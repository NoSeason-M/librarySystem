# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

图书管理系统 (Library Management System) — 毕业设计项目。前后端分离架构，基于图书采编、流通、检索、统计的全流程数字化管理。

**技术栈:** Vue 3 + TypeScript + Vite (前端) / Spring Boot 3.4 + JDK 21 (后端) / MySQL 8.0 (数据库)

---

## Quick Start

### Backend (Spring Boot)

```bash
# 进入后端目录
cd Server/librarySystemServer

# 用 Maven 编译
./mvnw clean compile

# 运行
./mvnw spring-boot:run

# 打包
./mvnw clean package -DskipTests

# 仅运行测试
./mvnw test
```

**后端默认地址:** http://localhost:8080
**API 文档 (Knife4j):** http://localhost:8080/swagger-ui.html

### Frontend (Vue 3)

```bash
# 进入前端目录
cd FRONT/librarySystemFront

# 安装依赖
npm install

# 开发模式运行 (热重载，默认端口 5173)
npm run dev

# 类型检查 + 构建
npm run build

# 预览构建产物
npm run preview
```

**前端开发地址:** http://localhost:5173 (Vite 代理 `/api` → `localhost:8080`)

### Database

```bash
# 初始化数据库 (需要 MySQL 8.0 运行中，先建表再插种子数据)
"D:\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p123456 < sql/init.sql
"D:\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p123456 < sql/seed_data.sql
```

数据库配置参数: `localhost:3306`, 用户名 `root`, 密码 `123456`, 库名 `library_system`

---

## Project Structure

```
├── README.md                   # 项目说明 (功能/技术栈/测试账号/快速开始)
├── PRD.md                      # 产品需求文档 (角色定义/功能全景/路由设计)
├── API.md                      # API 接口文档 (14 个模块, 见 API 模块总览)
├── role.md                     # 角色权限定义手册
├── test.md                     # 测试账号汇总
├── todo.md                     # 功能开发进度
├── CLAUDE.md                   # 本文件
├── sql/
│   ├── init.sql                # 建库建表脚本 (24 张表, 含外键, 无数据)
│   └── seed_data.sql           # 种子/演示数据脚本 (先 init 后执行)
├── scripts/                    # 辅助脚本 (md_to_docx.py, restyle_apply.py)
├── 毕设/                        # 毕业设计格式要求 / 报告封面模板
│
├── Server/
│   └── librarySystemServer/    # 后端 Spring Boot
│       ├── pom.xml             # Maven 配置 (Spring Boot 3.4.1, JDK 21)
│       └── src/main/
│           ├── java/com/library/librarysystem/
│           │   ├── LibrarySystemServerApplication.java  # 启动入口
│           │   ├── controller/  # REST API 入口 (15 个 Controller)
│           │   ├── service/     # 业务逻辑层
│           │   ├── mapper/      # MyBatis-Plus 数据访问 (注解式, 无 XML)
│           │   ├── entity/      # 数据库实体 (24 张表)
│           │   ├── dto/         # 数据传输对象
│           │   ├── config/      # 安全/MyBatis/CORS 配置
│           │   ├── security/    # JWT 认证过滤器
│           │   ├── aspect/      # 操作日志切面 (OperationLogAspect)
│           │   └── common/      # Result<T>/异常/注解 (OperationLog)
│           └── resources/
│               └── application.yml  # 数据源/Redis/MyBatis-Plus/备份/上传
│
└── FRONT/
    └── librarySystemFront/      # 前端 Vue 3 + TypeScript
        ├── package.json         # 依赖配置 (vue-router, axios, echarts)
        ├── tsconfig.app.json    # TypeScript 严格模式配置
        ├── vite.config.ts       # Vite 构建 + 开发代理配置
        └── src/
            ├── main.ts          # 应用入口 (注册 v-perm 指令)
            ├── App.vue          # 根组件
            ├── style.css        # 全局样式 + CSS 自定义属性 (设计 Token)
            ├── components/      # 通用组件 (index.ts 导出 8 个) + 功能组件
            ├── api/             # Axios 封装 + 11 个模块化 API 文件
            ├── router/          # Vue Router (懒加载路由 + 权限守卫)
            ├── directives/      # permission.ts → v-perm 按钮级权限指令
            ├── lib/             # 弹窗协调器/通知详情/动画字符共享状态
            ├── layouts/         # AdminLayout (管理端), ReaderLayout (读者端)
            └── views/           # 32 个页面组件 (见 Frontend Architecture)
```

---

## Architecture

### Backend Architecture

Spring Boot **分层架构**，按功能模块分包:

```
controller/  →  REST API (@RestController, @RequestMapping)
service/     →  业务逻辑 (@Service, @Transactional)
mapper/      →  MyBatis-Plus (@Mapper, LambdaQueryWrapper, 纯注解无 XML)
entity/      →  数据库实体 (@TableName, @Data)
dto/         →  请求/响应数据传输对象
config/      →  安全配置/MyBatis-Plus/CORS
security/    →  JWT 过滤器 + 认证逻辑
aspect/      →  操作日志 AOP 切面
common/      →  Result<T> 统一响应体, BusinessException, @OperationLog 注解
```

**核心依赖:**
- Spring Boot 3.4.1 (JDK 21)
- MyBatis-Plus 3.5.9 (ORM)
- Spring Security + JWT (jjwt 0.12.6)
- Knife4j 4.5 (API 文档)
- Hutool 5.8 (工具类)
- EasyExcel 4.0 (Excel 导入导出)
- Lombok (`@Data`, `@RequiredArgsConstructor`)
- Redis (spring-boot-starter-data-redis, 本地 127.0.0.1:6379)

#### Backend Coding Patterns

1. **依赖注入:** 使用 `@RequiredArgsConstructor` + `private final` 构造器注入
2. **控制器:** 每个 Controller 使用 `@RestController` + `@RequestMapping("/api/xxx")` + `@RequiredArgsConstructor`
3. **权限控制:** `@PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_CATALOGER')")` 在方法级别，全局 SecurityConfig 默认需要认证
4. **请求处理:** 增删改接口接收 `Map<String, Object>` 作为请求体 (灵活)，列表接口用 `@RequestParam` 参数
5. **响应:** 所有 Controller 方法返回 `Result<T>` (统一 `{code, message, data, timestamp}`)
6. **分页:** MyBatis-Plus `Page` + `LambdaQueryWrapper`，返回 `{records, total, size, current, pages}`
7. **事务:** 写操作 (增删改) 加 `@Transactional`
8. **异常:** 业务异常抛出 `BusinessException`，由 `GlobalExceptionHandler` 统一处理
9. **Mapper:** 字段映射为 `map-underscore-to-camel-case: true`，启用逻辑删除
10. **操作日志:** 需要记录操作的方法加 `@OperationLog(module=, action=, description=)` 注解，由 `aspect/OperationLogAspect` 自动切面写入 `sys_operation_log`（记录操作人/时间/IP/请求参数）
11. **定时任务:** `ScheduledTaskService` 用 `@Scheduled` 实现——每日 02:00 预约超时自动取消、03:00 逾期自动生成罚款（教师类型除外）、08:00 逾期/临期提醒通知

### Frontend Architecture

Vue 3 + Composition API (`<script setup lang="ts">`)，TypeScript 严格模式:

```
src/
├── api/              # Axios 实例 + 拦截器 (自动附加 JWT, Token 刷新)
│   ├── index.ts      # Axios 实例创建, 请求/响应拦截器, 自动刷新 Token
│   ├── auth.ts       # 认证 (登录/注册/登出/刷新/验证码/改密/me)
│   ├── books.ts      # 图书 (搜索/详情/副本/CRUD/导入导出/封面 + 分类树)
│   ├── borrow.ts     # 借阅 (借还/续借/当前/历史/读者摘要 + 预约)
│   ├── readers.ts    # 读者管理
│   ├── statistics.ts # 统计
│   ├── system.ts     # 系统管理 (用户/角色/菜单/配置/字典/日志/备份 + 公告)
│   ├── locations.ts  # 馆藏地点
│   ├── fines.ts      # 罚款
│   ├── favorites.ts  # 收藏
│   ├── notifications.ts # 通知
│   └── recommendations.ts # 推荐图书
│   # 注: 出版社接口无独立 api 文件，页面内直接 `http.get('/publishers')`
├── router/           # Vue Router (createWebHistory, 懒加载路由 + 守卫)
├── directives/
│   └── permission.ts # v-perm 按钮级权限指令 + hasPerm/hasMenu 判断
├── lib/              # 共享状态 (非 Pinia, 用 vue ref + 模块内导出)
│   ├── popupCoordinator.ts  # 全局弹窗队列 (公告/预约到书/通知详情, 单实例)
│   ├── notifDetail.ts       # 通知详情弹窗共享状态
│   └── animatedCharacters.ts # 登录/注册动画字符
├── components/       # 通用组件 (index.ts 导出 8 个) + 功能组件
│   ├── AppBtn.vue       # 按钮 (primary/secondary/danger/ghost)
│   ├── AppInput.vue     # 输入框 (default/focus/error/success)
│   ├── AppBadge.vue     # 标签组件
│   ├── AppNavItem.vue   # 导航项
│   ├── AppBookCard.vue  # 图书卡片
│   ├── AppStatCard.vue  # 统计卡片
│   ├── AppSearchBox.vue # 搜索框
│   ├── UserMenu.vue     # 用户下拉菜单
│   ├── AnimatedCharacters.vue  # 登录/注册页动画背景
│   ├── AnnouncementPopup.vue   # 系统公告弹窗
│   ├── NotifBell.vue / NotifDetailPopup.vue  # 消息通知铃铛 + 详情弹窗
│   ├── ReservationReadyPopup.vue  # 预约到书提醒
│   └── ContactModal.vue      # 联系我们弹窗
├── layouts/          # AdminLayout (管理端), ReaderLayout (读者端)
└── views/            # 32 个页面组件 (扁平目录, 无子文件夹)
    ├── 登录注册:      Login.vue, Register.vue
    ├── 读者端:        ReaderHome, BookSearch, BookDetail, ReaderDashboard,
    │                 ReaderBorrowing, ReaderHistory, ReaderReservations,
    │                 ReaderFavorites, ReaderFines, ReaderNotifications, ReaderSettings
    └── 管理端:        AdminDashboard, AdminBooks, AdminBorrowReturn, AdminReaders,
                      AdminReservations, AdminFines, AdminRecommendations,
                      AdminStatistics, AdminPublishers, AdminLocations,
                      AdminSettings + AdminSettings{Users,Roles,Menus,Config,Dicts,
                      Logs,Announcements,Backup}
```

#### Frontend Coding Patterns

1. **组件命名:** 通用组件使用 `App` 前缀 (AppBtn, AppInput)，使用 `defineOptions({ name: '...' })`
2. **样式方案:** 纯 CSS + CSS 自定义属性 (无 TailwindCSS、无 SCSS)，作用域样式 `<style scoped>`
3. **状态管理:** 无 Pinia/全局状态库 — 使用 `localStorage` 直接存储 token 和用户信息；跨组件共享状态用 `lib/` 下的模块级 `ref` 导出
4. **路由:** 懒加载 `() => import('...')`，`router.beforeEach` 守卫检查 token 和 `requiresAuth` meta；旧会话 (localStorage 缺 `permissions`/`menus` 键) 自动调用 `/auth/me` 回填
5. **HTTP 请求:** Axios 实例带拦截器，自动在请求头附加 `Bearer` token，401 时自动尝试 refresh token
6. **按钮级权限:** 用 `v-perm="'book:create'"` 指令 (对应 `hasPerm`)，后端登录时返回权限码存入 localStorage `permissions`；菜单可见性用 `hasMenu(id)` 判断 `menus`
7. **全局弹窗:** 系统公告/预约到书/通知详情共用一个弹窗队列 `lib/popupCoordinator.ts`，优先级 预约到书 > 通知详情 > 公告，同一时刻只展示一个
8. **设计系统:** 使用 CSS 自定义属性 (定义见 `style.css`)——统一颜色/圆角/字体 Token，页面样式基于这些变量组合
9. **Vite 代理:** `vite.config.ts` 配置 `/api` → `http://localhost:8080`

---

## Security & Auth

| 项目 | 说明 |
|------|------|
| 认证方式 | JWT Bearer Token (Access Token 2h, Refresh Token 7d) |
| Token 存储 | 前端 `localStorage` (`accessToken`, `refreshToken`) |
| Token 刷新 | Axios 响应拦截器自动检测 401，调用 `/api/auth/refresh` 无感刷新 |
| 安全配置 | Spring Security STATELESS 模式，CSRF 禁用 |
| 公开接口 | `/api/auth/login`, `/api/auth/register`, `/api/auth/refresh`, `/api/auth/captcha`, `/api/system/config/public` + Knife4j 文档路径 |
| 权限粒度 | 方法级 `@PreAuthorize` (四种角色: ROLE_ADMIN, ROLE_CATALOGER, ROLE_LIBRARIAN, ROLE_READER) + 细粒度权限码 (如 `book:create`) |
| 权限码来源 | 登录/刷新时后端返回 `permissions` (按钮权限码) 与 `menus` (可见菜单 ID)，前端存 localStorage，`v-perm` 指令控制按钮显隐，后端接口仍以权限码兜底 403 |

## Database

24 张表，MySQL 8.0 + InnoDB + utf8mb4：

**系统管理 (10):** `sys_user`, `sys_role`, `sys_user_role`, `sys_menu`, `sys_role_menu`, `sys_config`, `sys_dict`, `sys_dict_item`, `sys_operation_log`, `sys_backup`

**读者管理 (2):** `reader`, `reader_type`

**图书管理 (5):** `book_info`, `book_copy`, `category`, `publisher`, `location`

**流通管理 (3):** `borrow_record`, `reservation`, `fine_record`

**读者功能 (4):** `favorite`, `notification`, `announcement`, `book_recommendation`

MyBatis-Plus 配置: 逻辑删除字段 `deleted` (1=已删除, 0=未删除)，ID 策略 `auto`，开启下划线转驼峰

---

## API 模块总览

| 模块 | 基础路径 | 说明 |
|------|----------|------|
| Auth | `/api/auth` | 登录/注册/登出/刷新Token/验证码/改密/获取当前用户 (`/me`) |
| Books | `/api/books` | 图书搜索/详情/副本/热搜/新书 + 管理端CRUD/导入导出/封面上传/ISBN查重 |
| Categories | `/api/categories` | 图书分类管理 (树形) |
| Publishers | `/api/publishers` | 出版社 CRUD |
| Locations | `/api/locations` | 馆藏地点 CRUD |
| Borrow | `/api/borrow` | 当前借阅/借阅历史/读者摘要/借还书/续借 |
| Reservations | `/api/reservations` | 预约创建/取消/当前预约/取书确认 |
| Fines | `/api/fines` | 罚款列表/缴纳/豁免/批量操作 |
| Readers | `/api/readers` | 读者管理CRUD/挂失/冻结/重置密码 |
| Statistics | `/api/statistics` | 流通统计/馆藏统计/读者统计/借阅趋势/热门图书/最近活动 |
| Notifications | `/api/notifications` | 通知列表/未读数/标记已读/删除 |
| Announcements | `/api/announcements` | 公告 CRUD/发布 |
| Favorites | `/api/favorites` | 收藏增删查 |
| Recommendations | `/api/recommendations` | 推荐图书 |
| System | `/api/system` | 用户/角色/菜单/配置/字典/日志/公告/备份 |

**响应格式:** `{"code": 200, "message": "success", "data": {}, "timestamp": 1700000000000}`

---

## Design Tokens

CSS 自定义属性定义在 `FRONT/librarySystemFront/src/style.css`，所有页面和组件沿用统一风格:

| Token | CSS Variable | 值 | 用途 |
|-------|-------------|-----|------|
| bg-primary | `--bg-primary` | `#FFFFFF` | 卡片/输入框背景 |
| bg-secondary | `--bg-secondary` | `#F7F8FA` | 页面背景 |
| accent | `--accent` | `#4A9FD8` | 蓝色强调色 |
| accent-light | `--accent-light` | `#E8F4FD` | 浅蓝氛围色 |
| success | `--success` | `#34D399` | 成功/可用 |
| warning | `--warning` | `#FBBF24` | 警告/等待 |
| danger | `--danger` | `#F87171` | 危险/逾期 |
| text-primary | `--text-primary` | `#1A1A1A` | 主文字 |
| text-secondary | `--text-secondary` | `#666666` | 次要文字 |
| text-muted | `--text-muted` | `#888888` | 弱化文字 |
| border | `--border` | `#E5E7EB` | 边框色 |
| card-radius | `--card-radius` | `16px` | 卡片圆角 |
| input-radius | `--input-radius` | `12px` | 输入框圆角 |
| button-radius | `--button-radius` | `10px` | 按钮圆角 |

字体: Inter (正文/标题, `--font-sans`), Geist Mono (数据, `--font-mono`)

开发 UI 时以 `style.css` 中的这些 Token 为准（登录/注册页例外，使用 AnimatedCharacters 动画字符风格）。

---

## Key Notes

- **API 路径前缀:** 全部接口以 `/api` 开头 (如 `/api/books`, `/api/auth/login`)
- **Redis 已启用** — `spring-boot-starter-data-redis` + Lettuce 连接池，本地 `127.0.0.1:6379`（default 用户、无密码）。用途：① JWT 登出黑名单（`TokenBlacklistService`，key `auth:blacklist:{jti}`, TTL=token 剩余有效期）；② 登录验证码（`CaptchaService`，key `auth:captcha:{key}`, TTL=5min, 一次性使用）；③ 聚合结果缓存（`RedisCacheService`，通用 `getOrCompute(key, loader)` JSON 序列化 + `deleteByPrefix(prefix)` 失效，TTL=5min）——缓存热门图书（`books:hot:{limit}`）、新书（`books:new:{days}:{limit}`）与统计接口（`stat:*`：borrow/circulation/collection/readers/hot），写操作（图书增删改/副本增减/借还续/读者增改）触发失效。启动应用前需先启动 Redis 服务
- **前端无全局状态管理** — 不使用 Pinia/Vuex，用户信息和 token 存储在 `localStorage`；跨组件共享状态集中在 `src/lib/`（模块级 ref 导出）
- **前端无 lint/test 脚本** — `package.json` 只有 `dev`/`build`/`preview`，类型检查在 build 时执行；后端仅一个 Spring 上下文冒烟测试 (`LibrarySystemServerApplicationTests`)
- **前端构建含类型检查:** `npm run build` = `vue-tsc -b && vite build` (TypeScript 严格模式)
- **样式:** 使用纯 CSS + CSS 自定义属性，不含 TailwindCSS 或 SCSS
- **设计工具:** 使用 Pencil (.pen 文件) 做 UI 设计，通过 MCP `mcp__pencil__*` 工具操作
- **Router 守卫:** `router.beforeEach` 检查 `requiresAuth` meta 和 token；旧会话 (缺 `permissions`/`menus`) 自动回填
- **认证自愈:** 登录早于"权限码/菜单授权"功能的旧会话，守卫会调用 `/api/auth/me` 回填 roles/permissions/menus 到 localStorage
