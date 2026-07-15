# database

数据库资料目录，用于保存建表脚本、初始化数据和迁移脚本。

优先根据细化阶段数据库设计补齐 MySQL 8 脚本。

## SQL 编码与导入规范

- 所有 SQL 文件必须使用 UTF-8（无 BOM）保存，并在文件开头写入 `SET NAMES utf8mb4;`。
- 禁止使用未指定字符集的 MySQL 客户端导入含中文或特殊单位的脚本。
- 统一使用以下命令导入：

```powershell
mysql --default-character-set=utf8mb4 -u root -p lab_management -e "source database/migration/<脚本名>.sql"
```

- 导入后至少抽样查询中文字段及 `HEX(字段名)`；正常 UTF-8 中文不应出现 `3F`（问号替换字符）。
