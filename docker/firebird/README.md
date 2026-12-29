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