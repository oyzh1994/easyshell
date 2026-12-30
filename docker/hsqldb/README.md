# HSQLDB Server Docker 环境

使用本地 Alpine JRE 镜像构建 HSQLDB TCP Server，避免依赖第三方 HSQLDB 镜像。

## 1. 启动

在 `docker/hsqldb` 目录执行：

```bash
docker compose up -d --build
```

首次启动会创建持久化数据库 `easyshell` 并执行 `init.sql`，初始化 `DEMO` 模式和示例表。

## 2. EasyShell 连接

选择“添加连接 -> 数据库 -> HSQLDB”，切换为 TCP 模式：

```text
主机：127.0.0.1
端口：19001
数据库：easyshell
用户：SA
密码：easyshell@2026
```

连接环境中的关键配置：

```properties
urlMode=tcp
```

生成 URL：

```text
jdbc:hsqldb:hsql://127.0.0.1:19001/easyshell
```

## 3. 示例对象

`DEMO` 模式包含：

- `OBJECT_TEST`：自引用外键、检查约束、显式索引的主机对象测试表
- `TRIGGER_TARGET`：触发器目标表，接收 `OBJECT_TEST` 的插入/更新审计记录
- `COMPLEX_TYPES`：覆盖数值/字符/二进制/日期时间/布尔/UUID 的复杂类型表，含生成列 `C_TOTAL`
- `TRG_OBJECT_TEST_INSERT`、`TRG_OBJECT_TEST_UPDATE`、`TRG_COMPLEX_AUDIT`：SQL/PSM 触发器
- `V_OBJECT_TEST`、`V_TRIGGER_TARGET`、`V_COMPLEX_TYPES`：视图
- `FN_ADD`、`FN_LABEL`：SQL/PSM 函数
- `SP_RESET_STATUS`、`SP_NOOP`：SQL/PSM 过程
- `SEQ_OBJECT`、`SEQ_AUDIT`：序列

## 4. 常用命令

```bash
# 查看状态
docker compose ps

# 查看日志
docker compose logs -f hsqldb

# 执行 SQL
docker exec easyshell-hsqldb java -cp "/opt/hsqldb/hsqldb.jar:/opt/hsqldb" \
  HsqldbTool exec \
  "jdbc:hsqldb:hsql://localhost:9001/easyshell" SA "easyshell@2026" \
  "SELECT * FROM DEMO.OBJECT_TEST"

# 停止容器
docker compose down

# 停止并删除数据库数据
docker compose down -v
```

首次初始化时，容器会启动临时 HSQLDB Server，通过 `HsqldbTool init` 执行 `init.sql`（支持 SQL/PSM 的 `BEGIN ATOMIC ... END` 复合语句），随后设置 `SA` 密码并关闭临时实例；`start-hsqldb.sh` 只有在数据文件不存在时才执行初始化流程。`HsqldbTool.java` 在 Docker 构建阶段编译为 `HsqldbTool.class`，运行阶段只需要 JRE。
