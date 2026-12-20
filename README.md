# 玄武公寓（XuanWu Apartment）

玄武公寓是一套面向公寓运营人员和租客的长租管理系统，**本项目基于尚硅谷《尚庭公寓》课程项目开发**。仓库包含 Vue 管理端、租客端 H5 和 Spring Boot 后端。

运营人员可以在后台发布房源、安排看房、管理租约。租客可以在 H5 筛选房间、预约看房、确认租约，并在租期内申请续约或退租。

## 主要功能

| 模块 | 功能 |
| --- | --- |
| 运营工作台 | 查看今日待看房数量、可出租房间数和 30 天内到期的租约，切换近 7 天或 30 天的看房趋势 |
| 房源管理 | 维护公寓、房间、图片、设施、标签、杂费、租期和支付方式，控制房源上下架 |
| 预约与租约 | 租客预约具体房间，运营人员登记带看结果、创建租约、处理续约和退租申请 |
| 租客服务 | 手机验证码登录、按区域和租金筛选房源、查看房间详情和浏览历史、管理个人预约与租约 |
| 账号与权限 | 管理客户、岗位和员工，按身份控制后台菜单和接口访问，记录操作日志 |

例如，在工作台点击「30 天内到期」会打开租约管理页，自动带入租约状态和起止日期。运营人员可以直接查看需要跟进的租客和房间。

## 项目结构

```text
XuanWu-Apartment/
├── admin/                  管理端
├── app/                    租客端 H5
└── backend/                Maven 多模块后端
    ├── model/              公共实体、枚举和数据库映射
    ├── common/             统一响应、异常处理、JWT、缓存和公共配置
    └── web/
        ├── web-admin/      管理端接口，默认端口 8080
        └── web-app/        租客端接口，默认端口 8081
```

## 技术栈

| 层次 | 技术 |
| --- | --- |
| 管理端 | Vue 3、JavaScript、Element Plus、Pinia、Vue Router、Axios、Vite |
| 租客端 | Vue 3、TypeScript、Vant、Pinia、Vue Router、Axios、Vite、高德地图 |
| 后端 | JDK 21、Spring Boot 3.0.5、MyBatis-Plus 3.5.3.1、MySQL |
| 缓存与认证 | Spring Cache、Redis、JWT、EasyCaptcha、阿里云短信服务 |
| 存储与文档 | MinIO、Knife4j、springdoc-openapi |

## 核心设计

### 登录与权限

管理端使用账号、密码和图形验证码登录，租客端支持手机号密码登录和短信验证码登录。两端通过 `access-token` 请求头传递 JWT。登录拦截器将当前用户写入 `LoginUserHolder`，在请求结束后清理上下文。

租客在「个人中心 → 编辑资料」更换头像和昵称，在「账号安全」更换手机号或修改密码。换号需验证新旧两个号码，已有租约按租客账号保留，原合同联系方式不变。换号或改密后需要重新登录。

管理端使用 `@RequireIdentity` 声明接口所需身份，方法上的声明优先于类上的声明。Redis 用于记录登录失败次数、限制短信发送频率和校验验证码。

### 房源与缓存

省市区、标签、支付方式等字典数据通过 Spring Cache 管理。租客端查询房间详情时优先读取 Redis。后台修改房间后，在数据库事务提交成功后清除对应缓存。公寓信息发生变化时，关联房间的详情缓存也会失效。

### 统计与待办

工作台按预约日期统计待看房和已看房记录，自动为没有预约的日期补零。可出租房间需要已发布，且没有处于签约待确认、已签约、退租待确认或续约待确认状态的租约。

### 接口响应与日志

后端使用 `Result<T>` 统一返回 `code`、`message` 和 `data`，由全局异常处理器集中处理业务异常和参数校验错误。管理端通过 AOP 记录操作耗时和异常信息，对敏感字段脱敏。操作日志和租客浏览历史均采用异步写入。

## 本地运行

### 1. 获取代码与准备环境

```bash
git clone https://github.com/Maker-chenliang/XuanWu-Apartment.git
cd XuanWu-Apartment
```

准备 JDK 21、Maven、MySQL、Redis 和 MinIO。前端使用 Node.js 和 npm，两个前端共用开发环境时可选 Node.js 22.18 及以上的 22.x 版本。

在 MySQL 8 中创建名为 `lease` 的空数据库。先执行 [schema.sql](sql/schema.sql) 创建 29 张表，再执行 [data.sql](sql/data.sql) 导入基础数据和演示记录。请在同一连接中完整执行数据脚本。

旧库升级时，尚未完成密码字段扩容和手机号唯一索引迁移的库先执行 [migrate_app_login.sql](sql/migrate_app_login.sql)，再执行 [migrate_app_profile.sql](sql/migrate_app_profile.sql)。每份脚本仅执行一次。用最新建表脚本创建的库可跳过这两步。

**管理端演示账号**

导入示例数据后，使用下表中的账号、密码和登录页的图形验证码登录。以下账号仅供本地演示，部署到可公开访问的环境前请修改密码。

| 用户名 | 初始密码 | 身份 |
| --- | --- | --- |
| `admin` | `123456` | 超级管理员 |
| `manager` | `123456` | 管理员 |
| `agent01` | `123456` | 普通员工 |
| `support01` | `123456` | 普通员工 |

演示数据包含 6 位虚构租客、4 份租约和 6 条看房预约。日期以导入当天的北京时间为准，首页可查看待看房、即将到期、续约和退租待办。示例手机号仅用于数据关联，租客端短信登录需要使用能接收验证码的手机号。

### 2. 配置并启动后端

用 IntelliJ IDEA 打开 [backend/pom.xml](backend/pom.xml)，为两个启动类分别设置环境变量。

| 适用服务 | 环境变量 |
| --- | --- |
| 两端数据库 | `DB_URL`（完整 JDBC 地址）、`DB_USERNAME`、`DB_PASSWORD` |
| 两端认证和缓存 | `JWT_SECRET`（至少 32 字节的随机密钥）、`REDIS_HOST`（默认 localhost） |
| 管理端图片与租客端头像存储 | `MINIO_ENDPOINT`、`MINIO_ACCESS_KEY`、`MINIO_SECRET_KEY`、`MINIO_BUCKET` |
| 租客端短信服务 | `ALIYUN_ACCESS_KEY_ID`、`ALIYUN_ACCESS_KEY_SECRET`、`SMS_ENDPOINT`、`SMS_SIGN_NAME`、`SMS_TEMPLATE_CODE` |

为 `AppWebApplication` 单独配置上表中的 MinIO 变量，使用专用桶（例如 `lease-app`）。上传时自动创建缺失的桶，并将该桶的匿名策略设为仅允许读取 `avatars/*`。请勿与管理端共用存储桶。App 通过登录后的头像接口读取图片，手机无需直接连接 MinIO。

| 启动类 | 服务配置 | 本地接口文档 |
| --- | --- | --- |
| `AdminWebApplication` | [管理端配置](backend/web/web-admin/src/main/resources/application.yml) | [管理端 Knife4j](http://localhost:8080/doc.html) |
| `AppWebApplication` | [租客端配置](backend/web/web-app/src/main/resources/application.yml) | [租客端 Knife4j](http://localhost:8081/doc.html) |

### 3. 启动两个前端

首次运行时，分别将 [管理端配置示例](admin/.env.example) 和 [租客端配置示例](app/.env.example) 复制为各自目录下的 `.env.local`。通过 `VITE_APP_BASE_URL` 指定后端地址，默认分别连接 8080 和 8081 端口。

在仓库根目录打开两个终端，分别执行以下命令。

**管理端**

```bash
cd admin
npm ci
npm run dev
```

**租客端 H5**

```bash
cd app
npm ci
npm run dev
```

打开各终端输出的本地地址。使用高德地图时，在 `app/.env.local` 中填写 `VITE_AMAP_MAP_KEY` 和 `VITE_AMAP_MAP_SECRET_KEY`。Vite 会将前端引用的变量打包进客户端，生产部署时应通过服务端代理保管高德安全密钥。

## 项目来源

感谢尚硅谷《尚庭公寓》课程提供的项目基础和教学资料。本仓库用于学习和实践公寓租赁业务的前后端开发。
