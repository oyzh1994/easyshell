# Firebird 5.0.5 测试容器

本目录提供 EasyShell Firebird 专用协议真库回归所需的容器定义。

## 构建与启动

1. 下载官方 Linux 安装包（GitHub Release 无法访问时用此方式）：
   `Firebird-5.0.5.2084-0-linux-x64.tar.gz`，放到本目录。
2. 执行 `docker compose up -d --build`。
3. 数据库 `/firebird/data/easyshell.fdb` 不存在时由 `init.sql` 自动创建；账号 `SYSDBA`，密码 `masterkey`。

## 连接参数

| 项 | 值 |
| --- | --- |
| 主机/端口 | `127.0.0.1:13050`（容器内 3050） |
| 数据库路径 | `/firebird/data/easyshell.fdb` |
| 驱动 | Jaybird 6.0.7，`org.firebirdsql.jdbc.FBDriver` |
| JDBC URL | `jdbc:firebirdsql://127.0.0.1:13050//firebird/data/easyshell.fdb?charSet=UTF8` |

## 说明

- 镜像基于 `ubuntu:24.04`，安装包静默安装至 `/opt/firebird`，`gsec` 将 SYSDBA 密码设为 `masterkey`。
- `fbguard` 必须使用 `-forever`（带 `-daemon` 会直接退出）。
- 配置：`DatabaseAccess = Full`、`ServerMode = Super`、`WireCrypt = Enabled`、`AuthServer = Srp, Legacy_Auth`。
- `init.sql` 在全新库上初始化完整测试对象：3 张表（`object_test`、`trigger_target`、`complex_types`，覆盖自引用外键、唯一/检查约束、索引、注释、自增、时区/DECFLOAT/INT128 等类型）、3 个视图、2 个触发器、2 个函数、2 个过程、2 个序列和 2 个域，并写入与其它数据库对齐的样例数据（`ROOT-1/ROOT-2/CHILD-1/CHILD-2` 及 3 行复杂类型数据）。
- `init.sql` 不含 `CREATE DATABASE`/`CONNECT`/`COMMIT`，可直接粘贴到 EasyShell 查询页并针对已连接的 Firebird 库执行（可重复执行，会先清理同名测试对象）；容器首次启动由 `create-database.sql` 建空库后再执行 `init.sql`。
- 重建初始化库：`docker compose down -v && docker compose up -d --build`。