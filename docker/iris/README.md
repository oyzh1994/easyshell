# InterSystems IRIS 2025.3 测试容器

本目录提供 EasyShell IRIS 专用协议真库回归所需的容器定义与示例初始化脚本。

## 构建与启动

1. 本机需已有基础镜像 `easyshell/iris:2025.3`（InterSystems IRIS Community Edition 2025.3 基础镜像）。若缺失，请先通过官方基础镜像构建或加载该镜像。
2. 在本目录执行 `docker compose up -d --build` 构建并启动容器 `easyshell-iris`。
3. 容器健康检查通过后，使用 `_SYSTEM` / `Iris#Pass2026` 连接命名空间 `USER`。

## 连接参数

| 项 | 值 |
| --- | --- |
| 主机/端口（SuperServer） | `127.0.0.1:11972`（容器内 1972） |
| 管理控制台（Web） | `http://127.0.0.1:15273/csp/sys/`（容器内 52773） |
| 账号 / 密码 | `_SYSTEM` / `Iris#Pass2026`（密码来自 `password` 文件） |
| 命名空间（EasyShell 数据库节点） | `USER`（%SYS 命名空间用于实例级操作） |
| 默认 SQL 模式 | `SQLUser`（未显式限定表名时默认落在 `SQLUser`） |
| 协议类型 | `Iris`（`ShellPrototype.IRIS`，专用协议接入，非通用 JDBC） |
| 驱动 | `iris-jdbc` 3.11.1，`com.intersystems.jdbc.IRISDriver` |
| Maven 坐标 | `com.intersystems:intersystems-jdbc:3.11.1` |
| JDBC URL | `jdbc:IRIS://127.0.0.1:11972/USER` |

## 说明

- 镜像构建层仅拷贝 `password` 到 `/etc/iris/password` 并解压 `libfaketime.deb` 到 `/home/irisowner/faketime`；容器启动命令为 `["-p", "/etc/iris/password"]` 注入初始密码。
- `docker-compose.yml` 通过 `LD_PRELOAD` + `FAKETIME=-60d`（`DONT_FAKE_MONOTONIC=1`）将容器系统时钟回拨 60 天，用于规避社区版授权/时钟窗口问题；`cpuset: "0-3"` 限制使用 4 个 CPU。仅用于本地测试环境。
- 当前 compose 未挂载数据卷：容器内数据随容器销毁而丢失，`docker compose down` 后再 `up` 会回到初始状态；如需持久化请自行在 compose 中追加数据卷。
- IRIS 一个实例包含多个命名空间（namespace，EasyShell 树中显示为数据库），命名空间内再包含多个 SQL 模式（schema）。JDBC `Connection.setSchema` 在 IRIS 驱动中是 no-op，跨模式查询必须使用 `"模式"."表"` 全限定名（产品客户端已自动补前缀）。
- `init.sql` 初始化 `IRIS_DEMO` 模式：3 张表（`OBJECT_TEST` 自引用/所有者外键+唯一约束+内联列注释、触发器审计表 `TRIGGER_TARGET`、`COMPLEX_TYPES` 多类型表）、3 个视图、2 个触发器、2 个标量函数、2 个存储过程及对齐其他数据库的样例数据（`ROOT-1/ROOT-2/CHILD-1/CHILD-2`）。
- `init.sql` 不含客户端专有命令，可直接粘贴到 EasyShell 对 `USER` 命名空间打开的查询页执行；脚本可重复执行（先 `DROP SCHEMA IF EXISTS "IRIS_DEMO" CASCADE` 再重建）。
- `init.sql` 已按产品 `ShellIrisUtil.splitSqlBatches` 分隔在容器内连跑两遍验证通过。脚本内布尔列用 `BIT`（裸写 `BOOLEAN` 会被当作用户类 `User.BOOLEAN` 报 #5373），日期时间写标准 ISO 字符串字面量（避免 JDBC `%qpar` 把 `DATE '...'` 改写为 `DATE :%qpar` 导致语法错误），二进制列写字符串字面量（避免 `0x...`/`X'...'` 触发 JDBC Statement 字面量参数化异常），示例触发器体使用静态标记。
- 重建干净容器：`docker compose down && docker compose up -d --build`。

## 常用测试入口

在 EasyShell 根目录执行定向测试（严禁全量 `mvn test`）：

```
mvn -o "-Dtest=IrisIntegrationArchitectureTest,IrisClientIntegrationTest,IrisParamNarrowingIntegrationTest,IrisDataWorkflowIntegrationTest,IrisObjectLifecycleSafetyIntegrationTest,IrisQueryIndexRefreshIntegrationTest,IrisLLMToolsIntegrationTest,IrisTerminalIntegrationTest,IrisDesignAndUiIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false" test
```
