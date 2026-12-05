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

## base-i18n 文案约定（跨仓库，base 仓库）

- 业务模块**不得硬编码中英文文案**，所有 i18n 资源在 `base` 仓库 `base-i18n` 模块声明：**单字 → `base_i18n_*.properties`，组合词/短语 → `base_compound_*.properties`**；通过 `I18nHelper` 的常量 + 方法暴露。
- 组合键由 `I18nResourceBundle.compoundKey()` 拼接：`"base.compound." + 各 key 去掉 "base." 前缀后用 '.' 连接`。注意 `canNot` 是**驼峰**（`base.compound.canNot.write`），不是 `can.not`。
- 带参文案用 `{0}`/`{1}` 占位，走 `I18nHelper.withArgs(key, args...)`（内部 `String.replace`，不要用 `StringUtil.replace`）。
- 资源文件为 **latin-1 + `\uXXXX` 转义、CRLF**，8 种语言（zh_CN / zh_TW / en / ja_JP / ko_KR / de / fr_FR / it_IT）**键集合必须完全一致**。
- 改完 base-i18n 必须 `mvn -o -pl base-i18n install -DskipTests` 装到本地仓库，fx-base 才能编译到新文案。
- `FileChooserUtil` 里 `userDirectory("Desktop", "桌面")` 的中文是 Windows 本地化**真实目录名兜底**，不是 UI 文案，不要国际化。
