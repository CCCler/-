# 教学管理模块自动化测试报告

> 记录日期：2026-07-13  
> 范围：Phase 1–9B 当前工作区自动化回归；本文不代表生产部署或人工用户验收。

## 1. 验证环境

- 后端：Java 21、Spring Boot 3.3.5、Maven。
- 前端：Vue 3.5.13、TypeScript 5.7.2、Vite 6.x、Vitest 2.1.x。
- 数据源：项目 `backend/src/main/resources/application.yml` 所配置的本地 MySQL 环境。

## 2. 执行命令

```powershell
Set-Location backend
mvn.cmd -q test

Set-Location ../frontend
npm.cmd test
npm.cmd run build
```

`npm.cmd run build` 包含 `vue-tsc --noEmit` 与 Vite 生产构建。

## 3. 结果

| 验证项 | 结果 |
| --- | --- |
| 后端测试 | 35 个测试套件，148 个测试通过，0 失败，0 错误，0 跳过 |
| 前端测试 | 36 个测试文件，136 个测试通过 |
| TypeScript 类型检查 | 通过 |
| Vite 生产构建 | 通过 |
| Spring Boot 上下文启动测试 | 通过 |

教学专项测试覆盖任务、提交、批阅、预约并发、学生级实验过程、二维码解析、全景联动、统计权限、角色数据范围、后端筛选、图表类型和空数据状态。对应实现证据位于 `backend/src/test/java/com/hd/lab/teaching/` 和 `frontend/src/**/**.test.ts`。

## 4. 非验收项

本次没有宣称以下项目通过：

- 生产环境部署与回滚演练。
- 全浏览器端到端业务闭环。
- 真实并发容量、压力和长时间稳定性测试。
- 教师、学生和实验室管理员的正式用户验收。
- 历史数据全量迁移核对。

这些项目应在独立验收阶段执行并追加证据，不应从单元或集成测试结果推断。

## 5. 已知测试提示

- 部分 Vue 浅挂载测试会输出未注册 Element Plus 组件警告，但测试结果为通过；这属于测试桩配置噪声。
- Vite 构建输出既有大 chunk 警告，当前不阻断构建；风险见 [known-limitations.md](known-limitations.md)。
