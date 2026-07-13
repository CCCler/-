# backend

智慧实验室运行及管理平台后端工程。

## 技术栈

- Java 17
- Spring Boot 3
- Spring Security + JWT
- MyBatis Plus
- MySQL 8
- Maven

## 本地配置

数据库连接必须通过环境变量提供，示例：

```text
DB_URL=jdbc:mysql://localhost:3306/lab_management
DB_USERNAME=replace_me
DB_PASSWORD=replace_me
```

配置文件位置：

```text
src/main/resources/application.yml
```

## 启动

```bash
mvn spring-boot:run
```

默认端口：

```text
8080
```

## 已实现接口

```text
GET  /api/health
POST /api/auth/login
GET  /api/auth/me
POST /api/auth/logout
```

演示账号密码：

```text
admin / 123456
lab_manager / 123456
teacher01 / 123456
student01 / 123456
safety01 / 123456
leader01 / 123456
researcher01 / 123456
```

登录成功后，访问受保护接口时携带：

```text
Authorization: Bearer <token>
```
