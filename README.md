# 玄武公寓

| 目录 | 项目 | 本地运行 |
| --- | --- | --- |
| [admin](admin) | Vue 管理端 | 在目录中执行 `npm ci` 和 `npm run dev` |
| [app](app) | Vue 租客端 | 在目录中执行 `npm ci` 和 `npm run dev` |
| [backend](backend) | Spring Boot 后端 | 使用 JDK 21 和 Maven，分别启动 `AdminWebApplication`、`AppWebApplication` |

## 前端本地配置

在两个前端目录中分别将 `.env.example` 复制为 `.env.local`，按需修改 `VITE_APP_BASE_URL`。管理端默认连接 8080，租客端默认连接 8081。

租客端地图读取 `VITE_AMAP_MAP_KEY` 和 `VITE_AMAP_MAP_SECRET_KEY`。仅在本地填写。Vite 会把前端引用的变量打包进客户端，生产部署时应通过服务端代理保管高德安全密钥。

## 后端运行环境

准备 MySQL 的 `lease` 库、Redis 和相应业务表。两个服务的启动配置需要提供以下环境变量。

- 公共配置使用 `DB_URL`（完整 JDBC 地址）、`DB_USERNAME`、`DB_PASSWORD`、`JWT_SECRET`（至少 32 字节的随机密钥）。`REDIS_HOST` 默认使用 localhost。
- 管理端文件存储使用 `MINIO_ENDPOINT`、`MINIO_ACCESS_KEY`、`MINIO_SECRET_KEY`、`MINIO_BUCKET`。
- 租客端短信服务使用 `ALIYUN_ACCESS_KEY_ID`、`ALIYUN_ACCESS_KEY_SECRET`、`SMS_ENDPOINT`、`SMS_SIGN_NAME`、`SMS_TEMPLATE_CODE`。

数据库需包含 `operate_log` 表和 `view_appointment.room_id` 字段。
