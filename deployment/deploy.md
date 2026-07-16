# 智慧实验室平台生产部署指南

## 部署架构

```text
Internet / LAN
      |
      v
Ubuntu :80
      |
      v
Nginx unified gateway
  |-- /, /assets/*  -> frontend-dist (Vue production build)
  |-- /api/*        -> backend:8080
  |-- /ws/*         -> backend:8080 (WebSocket upgrade)
  |-- /files/*      -> /data/lab-files (read-only in Nginx)
  `-- /models/*     -> /data/lab-models (read-only in Nginx)
                            |
                     backend:8080
                       |          |
                       v          v
                    mysql:3306  redis:6379
                       |
                    mysql-data
```

只有统一入口 Nginx 发布宿主机端口。MySQL、Redis、后端和前端容器仅在 Compose 的 `lab-network` 网络内通信。前端 API 基地址为同源 `/api`，因此不需要在生产构建中写死服务器地址。

## 环境要求

- Ubuntu 24.04 LTS
- Docker Engine 29.x
- Docker Compose v2（使用 `docker compose`，不是旧的 `docker-compose`）
- 至少 2 CPU、4 GB 内存；按默认 JVM 参数建议 8 GB 或以上
- 服务器开放 TCP 80；正式公网环境建议另行配置 443/TLS
- `/data` 所在磁盘有足够空间存放数据库、GLB、图片、上传附件和实验报告

检查版本：

```bash
docker --version
docker compose version
```

## 当前项目部署审计与风险

1. 后端 `application.yml` 实际读取 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD`，不是直接读取 `MYSQL_*`。Compose 已同时注入两组变量，`DB_*` 用于当前程序，`MYSQL_*` 留作明确的数据库连接元数据。
2. 后端上传代码使用 `System.getProperty("user.dir")/uploads`，尚未提供统一的可配置存储根目录。镜像固定 `WORKDIR /app`，并把宿主机文件目录挂载到 `/app/uploads`；若业务代码未来改变工作目录或存储实现，需要同步调整挂载点。
3. 当前上传分散在 `uploads/duty`、`uploads/eln`、`uploads/teaching/submissions`。部署前必须迁移已有 `backend/uploads/`，否则数据库记录仍在但文件会缺失。
4. GLB 当前同时存在于仓库 `models/` 和 `frontend/public/models/`。生产 Dockerfile 不复制 GLB，只复制模型清单 JSON；必须把所需 `.glb` 独立放入 `/data/lab-models`，其文件名需与数据库/前端 URL 完全一致。
5. 前端默认模型 URL 是 `/models/lab.glb`，数据库中也可能保存模型 URL。Nginx 已提供 `/models/`，但需要人工核对数据库 `panorama_scene.resource_url/cover_url` 等实际字段值和磁盘文件名。
6. 当前后端包含 Redis 实现的人脸挑战、失败锁定和限流逻辑，因此完整栈加入了 Redis。未部署独立人脸识别服务，默认 `APP_FACE_ENABLED=false`；启用人脸功能前需要把现有 `face-service`、模型、加密密钥和 HTTPS 一并纳入生产架构。
7. `app.qrcode.frontend-base-url` 在基础配置中是开发期固定 IP。生产 profile 用 `APP_QRCODE_FRONTEND_BASE_URL` 覆盖，部署时必须改为真实域名或服务器地址。
8. SQL dump 使用 `utf8mb4_0900_ai_ci`，适配 MySQL 8，不适合直接降级到 MySQL 5.7。两个 dump 不包含 `CREATE DATABASE`/`USE`，由 MySQL 镜像创建并选定 `MYSQL_DATABASE` 后导入。
9. `hd_lab_data.sql` 约 35 MB，首次初始化可能较慢。后端会等待 MySQL healthcheck，但仍应通过日志确认两个脚本都完成。
10. 当前方案只发布 HTTP 80。涉及登录、JWT、上传或人脸数据的公网部署必须补充 HTTPS、域名、证书轮换和防火墙策略。
11. 当前前端生产构建成功，但 Vite 报告多个压缩后超过 500 kB 的 chunk，最大的约 1.26 MB；不阻塞部署，但弱网络下首屏和 3D 页面加载性能需要后续通过代码分包优化。本次未按约束修改业务代码。

## 第一次部署

### 1. 获取代码

```bash
git clone <YOUR_GIT_REPOSITORY_URL> lab-management-platform
cd lab-management-platform
```

### 2. 创建环境文件

```bash
cp deployment/.env.example deployment/.env
nano deployment/.env
```

至少替换以下值：

- `MYSQL_ROOT_PASSWORD`
- `MYSQL_PASSWORD`
- `REDIS_PASSWORD`
- `JWT_SECRET`
- `APP_QRCODE_FRONTEND_BASE_URL`

需要 AI 草拟/分析功能时还应填写 `DEEPSEEK_API_KEY`；留空时相关接口会返回“AI 服务暂未配置 API Key”。

可使用十六进制随机值，避免 `.env` 中的 `$` 被 Compose 插值：

```bash
openssl rand -hex 32
openssl rand -hex 48
```

不要提交 `deployment/.env`。生产 JWT 密钥变更会使已有 token 失效。

### 3. 创建持久化目录

默认路径为 `/data/lab-files` 和 `/data/lab-models`：

```bash
sudo mkdir -p /data/lab-files /data/lab-models
sudo chown -R 10001:10001 /data/lab-files
sudo chmod -R u=rwX,g=rX,o=rX /data/lab-files
sudo chown -R root:root /data/lab-models
sudo chmod -R u=rwX,g=rX,o=rX /data/lab-models
```

后端镜像中的非 root 用户 UID/GID 为 `10001:10001`。如果 `.env` 修改了宿主机路径，对新路径执行相同操作。

将 GLB 放到外部目录，不放进镜像：

```bash
sudo cp models/*.glb /data/lab-models/
sudo chmod 0644 /data/lab-models/*.glb
```

如果旧环境已有上传文件，迁移后再启动：

```bash
sudo rsync -a backend/uploads/ /data/lab-files/
sudo chown -R 10001:10001 /data/lab-files
```

### 4. 构建并启动

```bash
cd deployment
docker compose config --quiet
docker compose build
docker compose up -d
```

所有服务都设置了 `restart: unless-stopped`。Docker 服务随系统启动后，未被人工停止的容器会自动恢复：

```bash
sudo systemctl enable --now docker
```

## 数据库首次初始化

Compose 将以下文件只读挂载到 MySQL 官方初始化目录，并用文件名前缀保证顺序：

1. `database/backup/hd_lab_schema.sql` -> `01-hd_lab_schema.sql`
2. `database/backup/hd_lab_data.sql` -> `02-hd_lab_data.sql`

它们只会在 `mysql-data` 为空时自动执行。首次启动查看日志：

```bash
docker compose logs -f mysql
```

看到初始化完成并且 MySQL healthy 后，再检查后端。若 `mysql-data` 已存在，修改或替换 SQL 文件不会自动重放，这是 MySQL 官方镜像的预期行为。

确需向已有数据库手工导入时，先备份并确认脚本中的 `DROP TABLE` 行为，再运行：

```bash
docker compose exec -T mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE"' < ../database/backup/hd_lab_schema.sql
docker compose exec -T mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE"' < ../database/backup/hd_lab_data.sql
```

不要在生产库上通过删除 `mysql-data` 来“重新初始化”，除非已经确认可以永久丢弃所有数据库数据。

## 服务检查

查看状态：

```bash
docker compose ps
```

查看日志：

```bash
docker compose logs -f backend
docker compose logs -f nginx
docker compose logs -f mysql
```

基础连通性检查：

```bash
curl -fsS http://127.0.0.1/ >/dev/null
curl -fsS http://127.0.0.1/api/health
curl -fsS http://127.0.0.1/actuator/health
curl -I http://127.0.0.1/models/lab.glb
```

浏览器还应验证：登录、列表 API、Vue 深层路由刷新、GLB 加载、图片/附件上传与下载。

## 更新部署

在项目根目录执行：

```bash
git pull
cd deployment
docker compose build
docker compose up -d
docker compose ps
```

前端镜像重建后，`frontend` 容器会把新 dist 刷新到共享 `frontend-dist`；Nginx 无需把 GLB 或上传文件复制进镜像。数据库和宿主机文件挂载不会因镜像更新丢失。

若更新包含数据库变更，应按项目发布说明单独执行经过审核的 migration；本方案不会在已有 `mysql-data` 上自动重放初始化 dump。

## 数据库备份与恢复准备

在 `deployment/` 下创建备份：

```bash
mkdir -p backups
docker compose exec -T mysql sh -c 'exec mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" --single-transaction --routines --triggers --events "$MYSQL_DATABASE"' > "backups/lab_management_$(date +%Y%m%d_%H%M%S).sql"
```

同时备份宿主机文件和模型目录：

```bash
sudo tar -czf "backups/lab_files_$(date +%Y%m%d_%H%M%S).tar.gz" -C /data lab-files
sudo tar -czf "backups/lab_models_$(date +%Y%m%d_%H%M%S).tar.gz" -C /data lab-models
```

定期把备份复制到另一块磁盘或对象存储，并实际演练恢复。只有生成 dump、没有验证恢复，不算完整备份。

## 生产配置说明

`deployment/backend/application-prod.yml` 被复制到镜像外部配置目录 `/app/config/application-prod.yml`，不会覆盖 `backend/src/main/resources/application.yml`。`SPRING_PROFILES_ACTIVE=prod` 激活它，Spring Boot 再从 Compose 环境变量注入数据库、Redis、JWT、二维码 URL、连接池、上传大小等值。

变量关系：

| 目的 | Compose 输入 | 后端实际读取 |
|---|---|---|
| 数据库地址 | `MYSQL_HOST/PORT/DATABASE` | Compose 组装为 `DB_URL` |
| 数据库账号 | `MYSQL_USER/MYSQL_PASSWORD` | `DB_USERNAME/DB_PASSWORD` |
| JWT | `JWT_SECRET` | `JWT_SECRET` |
| JVM | `JAVA_OPTS` | 启动命令展开为 `java -Xms... -Xmx... -jar app.jar` |
| 上传文件 | `LAB_FILES_HOST_PATH` | 绑定到固定工作目录 `/app/uploads` |
| GLB | `LAB_MODELS_HOST_PATH` | Nginx `/models/` 直接读取 |

应用日志只写 stdout/stderr，由 `docker compose logs` 或 Docker 日志驱动收集，不在容器可写层维护日志文件。

## 常见问题

### MySQL 启动失败

```bash
docker compose ps mysql
docker compose logs --tail=200 mysql
docker volume inspect hd-lab_mysql-data
```

检查 `.env` 密码、磁盘空间、SQL 语法和数据目录权限。若日志显示初始化脚本失败，保留日志并先修复原因；只有确认没有有效数据时才可执行 `docker compose down -v` 重新初始化，该命令会删除全部 Compose named volumes。

### 后端连接数据库失败

```bash
docker compose ps mysql backend
docker compose logs --tail=200 backend
docker compose exec backend sh -c 'echo "$DB_URL"'
```

确认主机名是 Compose 服务名 `mysql`，不能写 `localhost`；确认 `MYSQL_USER/MYSQL_PASSWORD` 与首次创建 `mysql-data` 时一致。修改 `.env` 不会自动修改已有 MySQL 用户密码。

### 前端刷新出现 404

确认请求经过端口 80 的 `nginx` 服务，检查配置加载结果：

```bash
docker compose exec nginx nginx -t
docker compose exec nginx nginx -T | grep -A3 'location /'
```

`location /` 必须保留 `try_files $uri $uri/ /index.html;`。不要直接把内部 `frontend` 容器作为公网入口。

### 文件上传或访问 403/404

```bash
ls -ld /data/lab-files /data/lab-models
sudo chown -R 10001:10001 /data/lab-files
sudo chmod -R u=rwX,g=rX,o=rX /data/lab-files /data/lab-models
docker compose exec backend sh -c 'id && ls -ld /app/uploads'
docker compose exec nginx sh -c 'ls -ld /srv/files /srv/models'
```

上传 API 保存到 `/app/uploads`；公开 `/files/` 和 `/models/` 由 Nginx 只读访问。现有部分业务下载路径仍是 `/api/eln/files/*` 或 `/api/duty/photos/*`，这些请求会转发后端，不应改写成 `/files/`。

### GLB 无法加载

核对 URL、大小写、空格和实际文件名：

```bash
find /data/lab-models -maxdepth 1 -type f -printf '%f\n'
curl -I http://127.0.0.1/models/lab.glb
docker compose logs --tail=100 nginx
```

Linux 文件名区分大小写。数据库或前端引用 `/models/lab.glb` 时，磁盘必须存在同名文件。

## 上线前人工确认清单

- `.env` 所有 `CHANGE_ME` 已替换，且文件未提交 Git。
- 生产域名/IP 已写入 `APP_QRCODE_FRONTEND_BASE_URL`。
- `/data/lab-files` 已迁移全部历史图片、附件和实验报告。
- `/data/lab-models` 已放置所有数据库/前端引用的 GLB，文件名大小写一致。
- `hd_lab_schema.sql` 与 `hd_lab_data.sql` 是本次发布对应版本，并已在空库演练初始化。
- `docker compose ps` 所有服务 healthy，API、深层路由刷新、上传下载、GLB 均完成实机验证。
- 公网部署已增加 HTTPS、证书续期、防火墙、异地备份、日志轮转和监控告警。
- 如需 AI 功能，已安全注入 `DEEPSEEK_API_KEY` 并验证第三方 API 出网策略；不需要时保持为空。
- 如需管理员人脸功能，另行部署并验证 `face-service`、ONNX 模型、Redis、HTTPS、`FACE_EMBEDDING_KEY_BASE64` 等完整链路后，才将 `APP_FACE_ENABLED` 改为 `true`。
