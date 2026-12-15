# Db2 测试环境（Docker）

用于验证 EasyShell 的 DB2 协议接入，使用 IBM 官方 Db2 Community Edition 镜像。

## 镜像与架构说明

- 镜像：`ibmcom/db2:latest`（IBM 官方发布，等价于 `icr.io/db2_community/db2`）。
- 官方镜像只提供 `linux/amd64`，在 Apple Silicon 上通过模拟运行，因此 `docker-compose.yml` 中显式声明 `platform: linux/amd64`。
- 首次启动需要初始化实例并创建数据库，模拟环境下约需 5~10 分钟。

若 `icr.io` 不可达，可先通过镜像加速器拉取并重命名：

```bash
docker pull --platform linux/amd64 docker.1ms.run/ibmcom/db2:latest
docker tag docker.1ms.run/ibmcom/db2:latest ibmcom/db2:latest
```

## 启动 / 停止

```bash
cd docker/db2
docker compose up -d
docker compose logs -f          # 观察初始化进度
docker compose down             # 停止容器（保留数据卷）
docker compose down -v          # 停止并删除数据卷，下次启动重新初始化
```

健康检查通过即表示数据库可用：

```bash
docker ps --filter name=easyshell-db2
```

## 连接信息

| 项目 | 值 |
| --- | --- |
| 主机 | `127.0.0.1` |
| 端口 | `15000`（容器内 50000，宿主机避开默认端口） |
| 数据库 | `TESTDB` |
| 用户名 | `db2inst1` |
| 密码 | `easyshell` |
| 业务模式 | `DEMO` |
| JDBC URL | `jdbc:db2://127.0.0.1:15000/TESTDB` |

EasyShell 中新建 DB2 连接后，Schema 通过连接树节点选择，不需要在连接表单里填写默认模式。

## 初始化脚本

| 文件 | 内容 |
| --- | --- |
| `init.sql` | 创建 `DEMO` 模式、`OBJECT_TEST`（两条自引用外键、两条检查约束、两条索引）与 `TRIGGER_TARGET`（触发器目标表）、`V_OBJECT_TEST`/`V_TRIGGER_TARGET` 视图、`SEQ_OBJECT`/`SEQ_AUDIT` 序列、`T_CODE`/`T_AMOUNT` DISTINCT 类型与示例数据 |
| `02_objects.sql` | 复合语句对象：触发器 `TRG_OBJECT_TEST_INSERT`/`TRG_OBJECT_TEST_UPDATE`、过程 `P_NOOP`/`P_RESET_STATUS`、函数 `F_ADD`/`F_LABEL` |
| `03_complex_types.sql` | `COMPLEX_TYPES` 复杂类型表：数值、DECFLOAT、字符、日期时间、BLOB/CLOB、BINARY/VARBINARY、XML、空字符串和 NULL，以及 `V_COMPLEX_TYPES` 视图 |
| `04_view_diagnostic.sql` | 历史诊断脚本，仍引用旧 `V_EMP_DEPT`/`EMP`/`DEPT`，需按新对象调整后使用 |
| `05_view_update_probe.sql` | 历史更新探测脚本，仍引用旧 `V_EMP_DEPT`，需按新对象调整后使用 |

前三个脚本挂载到容器内 `/var/custom/`，由镜像的初始化流程在数据库创建完成后执行（镜像会直接执行 `/var/custom/` 下的文件，因此需手动用 `db2 -tvf` 或在 EasyShell 查询页整段执行；脚本不含 `CONNECT`，CLP 执行前先 `db2 connect to TESTDB`，JDBC/EasyShell 已连接目标库）。
`init.sql`、`02_objects.sql`、`03_complex_types.sql` 均为幂等脚本：先按依赖顺序删除旧对象（不存在时跳过），再重建并插入固定样例数据，可重复执行。
脚本使用 DB2 CLP 的 `--#SET TERMINATOR @` 指令，避免复合语句内部的分号提前结束语句。

若 `02_objects.sql` 未被执行，可手动运行：

```bash
docker exec -it easyshell-db2 su - db2inst1 -c "db2 connect to TESTDB && db2 -tvf /var/custom/02_objects.sql"
```

## 常用验证命令

```bash
# 进入实例用户
docker exec -it easyshell-db2 su - db2inst1

# 在容器内执行 SQL
docker exec -it easyshell-db2 su - db2inst1 -c "db2 connect to TESTDB && db2 \"select count(*) from DEMO.OBJECT_TEST\""
```

当前 `ibmcom/db2:latest` 实际为 **DB2 11.5.8.0**，`jcc` 驱动 12.1.5.0 连接时报 `DRIVER=4.38.7`。

## 执行计划（EXPLAIN）说明

DB2 11.5 的 `EXPLAIN PLAN FOR` 默认把解释数据写入 **`SYSTOOLS`** 模式下的解释表，
而不是连接当前模式（`CURRENT SCHEMA`）。EasyShell 因此按以下方式处理：

1. `EXPLAIN PLAN FOR` 报 `SQLCODE=-219/-204` 时，自动执行
   `CALL SYSPROC.SYSINSTALLOBJECTS('EXPLAIN','C',NULL,'SYSTOOLS')` 建表（参数为
   `toolname, action, tablespace, objectschema`，第三参数是表空间）；
2. 建表后重试一次 `EXPLAIN PLAN FOR`；
3. 查询执行计划时按 `MAX(EXPLAIN_TIME)` 在 `SYSTOOLS`、当前模式之间定位实际写入的解释表。

`SYSTOOLS.OBJECT_METRICS` 已存在时上述安装过程会返回 `SQL0601N`，解释表仍会被创建，
EasyShell 会忽略该异常并以重试结果为准。

## 数据量说明

`EMP` 表初始化 5 行数据，`DEPT` 表 3 行，足以覆盖：

- 主键/外键/索引/唯一约束的元数据读取；
- 自增列（IDENTITY）的当前值与下一值；
- CLOB/BLOB/XML 大字段与空字符串（`''` 与 `NULL` 语义不同）的导入导出；
- 分页查询（OFFSET/FETCH）与执行计划。
