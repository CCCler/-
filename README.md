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
