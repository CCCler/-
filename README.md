# 智慧实验室运行及管理平台

本目录是项目构建阶段的工程骨架，用于承载后端源码、前端源码、数据库脚本、接口资料、部署资料和阶段交付文档。

## 技术栈

- 后端：Spring Boot、Spring Security、MyBatis Plus、Redis
- 前端：Vue 3、Vite、Element Plus、Pinia、Axios、ECharts
- 数据库：MySQL 8
- 部署：Nginx、Spring Boot JAR、MySQL、Redis

## 目录说明

| 目录 | 用途 |
| --- | --- |
| backend | 后端工程源码 |
| frontend | 前端工程源码 |
| database | 建表脚本、初始化数据和迁移脚本 |
| docs | 项目阶段文档归档 |
| api | 接口集合、Mock 数据和接口调试资料 |
| deploy | Nginx 配置、部署脚本和部署说明 |
| assets | UML 图片、运行截图和演示资源 |

## 构建阶段优先模块

构建阶段优先完成 P0/P1 核心功能：

- 认证与权限
- 设备管理
- 场地预约
- 物联网环境
- 安全管理
- 教学管理
- 耗材药剂
- 效能管理

P2 模块先保留接口、页面入口和扩展设计说明。

## 管理员人脸二次认证

普通用户仍使用账号密码登录。管理员密码验证成功后只取得 120 秒的人脸票据和随机活体动作；浏览器先采集 2 帧正脸基准，再按动作提示采集 8 帧，Python 服务先判断眨眼、转头或张嘴动作，再使用 SFace 比对加密保存的人脸特征。只有成功后端才签发带 `faceVerified=true` 的管理员 JWT。系统不保存原始照片或视频。

```mermaid
flowchart LR
  A[浏览器 HTTPS] -->|账号密码| B[Spring Boot]
  B -->|票据和随机动作| C[(Redis)]
  A -->|票据和连续帧| B
  B -->|活体及特征比对| D[Python OpenCV 服务]
  B -->|加密特征和审计| E[(MySQL)]
  B -->|faceVerified JWT| A
```

安全限制：票据一次性使用且 120 秒过期；连续失败 5 次锁定 15 分钟；每个来源 IP 每分钟最多请求 10 次。基础运动活体只能降低静态照片攻击风险，不能替代具备深度、红外或专业反翻拍能力的商业活体方案。

### 准备环境

1. 复制 `.env.example` 为本机 `.env`，替换所有占位符。`JWT_SECRET` 至少 32 个随机字节，`FACE_EMBEDDING_KEY_BASE64` 必须是 32 个随机字节的 Base64。不要提交 `.env`。
2. 将 YuNet 检测模型和 SFace 识别模型放入 `face-service/models/`；ONNX 文件已被 Git 忽略。YuNet 采用 MIT 许可，SFace 模型目录包含 Apache 2.0 许可，发布时需保留对应许可和通知。
3. 按顺序执行数据库迁移：

```bash
mysql -u <user> -p lab_management < database/migration/2026-07-13-admin-face-auth.sql
mysql -u <user> -p lab_management < database/migration/2026-07-13-face-auth-liveness.sql
```

### 本地启动顺序

1. 启动 MySQL 和 Redis，并将 `.env` 中的变量注入后端进程。
2. 在 `face-service` 创建虚拟环境，执行 `pip install -r requirements.txt`，再执行 `uvicorn app.main:app --host 127.0.0.1 --port 8090`。
3. 在 `backend` 执行 `mvn spring-boot:run`。
4. 在 `frontend` 执行 `npm install && npm run dev`。

管理员首次尚无人脸档案时，可在密码登录生成票据后调用 `POST /api/auth/face/enroll/initial`，同时提交票据、再次输入的密码和一张合格人脸图片。该操作仅允许票据对应的未录入管理员执行，并会消费票据；完成后需重新登录。已录入管理员更新自己的人脸需使用已通过二次认证的 JWT 调用 `POST /api/auth/face/enroll`。

### 生产部署

`deploy/docker-compose.face-auth.yml` 提供 Redis、Python 服务、后端和 HTTPS 前端的部署骨架。先准备外部 MySQL、模型文件、正式 TLS 证书和 `.env`，再执行：

```bash
docker compose --env-file .env -f deploy/docker-compose.face-auth.yml up --build -d
```

摄像头 API 在生产浏览器中要求安全上下文，必须通过 HTTPS 访问；用户还必须在浏览器权限提示中允许摄像头。证书私钥仅以只读挂载方式进入前端容器。后端和 Python 人脸服务不应直接暴露到公网。

### 环境变量

完整清单和安全占位值见 `.env.example`，主要包括数据库/Redis 连接、JWT 密钥、AES-256 特征密钥、人脸服务地址与超时、相似度阈值、失败锁定/限流参数、模型路径和基础活体阈值。

### 删除人脸数据

经授权的数据库管理员可执行 `DELETE FROM admin_face_profile WHERE user_id = ?;` 删除指定管理员的加密人脸特征，并清理其 `face:failures:{userId}`、`face:lock:{userId}` 键。`face_auth_log` 仅保存认证结果、分数和客户端元数据，不含照片、视频或人脸特征；其保留期应按组织审计政策执行。
