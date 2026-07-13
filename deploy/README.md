# deploy

部署资料目录，用于保存 Nginx 配置、部署脚本和部署说明。

管理员人脸认证的生产部署骨架见 `docker-compose.face-auth.yml`。该编排要求：外部 MySQL 已完成两个人脸迁移、`face-service/models` 已放置模型、根目录存在未提交的 `.env`、TLS 证书路径有效。前端容器只开放 HTTPS 443，后端与 Python 服务仅在内部网络互通。
