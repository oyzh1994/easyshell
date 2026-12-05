# easyshell 项目长期记忆

## 协作约定（必须遵守）

- **提交必须显式授权**：除非用户在当前消息中明确要求「提交 / commit / 推送」，否则**不得自行执行 `git commit`、`git push`、`git tag` 等写操作**。改动完成后只做汇报与自查（`git status` / `git diff` 只读），把提交决定权留给用户。涉及 fx-base 等关联仓库同理。
- 涉及多仓库改动时，先说明每个仓库的改动点，等用户确认后再分别提交。

## 技术背景速查

- 数据库方言客户端共 9 个：MySQL、MariaDB、PostgreSQL、Oracle、SQL Server、DB2、H2、SQLite、达梦（Dameng），统一继承 fx-base `fx-db` 的 `DBClient`。
- 契约入口（`createFunction(DBFunctionCreateParam)` 等）必须按「方法名 + 形参类型」精确覆写；便捷重载不能替代契约实现，不支持时须显式抛 `ShellException`，禁止留空实现。
- 模板方法（`dropViewIfExists` / `dropEventIfExists`）必须先 `select` 真实对象再删除，禁止把基类对象透传给方言强转。
- 驱动目录：测试态 `~/.easyshell_dev/drivers`，生产态 `~/.easyshell/drivers`，子目录名形如 `h2-2.5-or-later-remote-2.5.252`，内含 jar 与 `meta.json`。
- 测试类若依赖 `ShellJdbcDriverContext` 的静态初始化，必须在**每个**测试类各自的 `static` 块中 `Class.forName`，否则「单独跑失败、全量跑通过」。
- 审计脚本：`tools/dbclient-param-audit.py`（`--silent-entries` 检查契约空实现被便捷重载掩盖）。
- 已知环境遗留：`fx-plus:1.3.8` 依赖的 `cn.oyzh.common.xml.XMLReader` 在 `base-common:1.0.5` 中缺失，导致 11 个架构/FXML 测试失败，与业务改动无关。
