# Microsoft Access 收尾遗留清单

> 2026-12-20 于分支 `Access` 基线提交 `7cfcdd2f3` 后建立。
> 使用方式：按「一、文档与提示同步 → 二、健壮性核实与修复 → 三、可选补充」逐项推进，完成一项勾选并补充「结果/验证」；未授权前不提交。

## 一、文档与提示同步（低成本，优先）

- [x] **A1** `src/main/resources/llm/access_tool.txt`：仍写「DDL 仅部分支持（建表、加列、重命名表、删除表、清空表、建索引），不支持修改/删除列和删除索引；视图只读」，与现状（整表重建支持改/删列，删除/克隆索引可用，视图支持 CRUD 与设计）相反，会直接误导 LLM 回答。
  - 处理：改写为当前真实能力与边界（CHECK 不支持、触发器/函数/过程/序列/类型不存在、简单单表查询视图可读写、复杂查询只读）。
  - 验收：文本与 `ShellAccessClient` 实际支持能力一致，无「视图只读」「不支持删除索引」等过时表述。
  - 结果（2026-12-20）：已改写为表/索引完整设计、视图 CRUD 与可更新视图、CHECK 不支持、触发器/函数/过程/序列/事件/类型不存在、密码文件暂不支持。验证：全仓检索无「视图只读」「不支持删除索引」残留，测试无该文本断言。
- [x] **A2** `ShellAccessClient.java` 类 Javadoc（约 134-135 行）：写「视图只读浏览」「DDL 仅支持建表、加列、重命名表、删除表、清空表与建索引；列修改/删除、索引删除不支持」。
  - 处理：更新为视图经 Jackcess 写回、列/索引变更走整表重建、CHECK 恒不支持。
  - 验收：Javadoc 与实现一致；`ShellAccessArchitectureTest` 不受影响。
  - 结果（2026-12-20）：已更新两条列表项（视图经 Jackcess 写回与可更新判定；DDL 含整表重建范围与 CHECK 恒不支持）。
- [x] **A3** `ShellAccessTabPane.java` 类注释（约 67-68 行）：写「只承载主页、查询、表/视图记录与终端；不支持的表/视图设计、索引、触发器、函数、过程等页面不提供」。
  - 处理：改为实际承载主页、查询、表/视图设计、索引设计、表/视图记录、终端；仅 Access 不支持的对象页不提供。
  - 结果（2026-12-20）：类注释已同步。
- [x] **A4** `docs/access/implementation-and-test-report.md` §5「已知限制与后续建议」第 3、4 条：仍把「视图只读」「索引只读/无设计器/数据工作流不提供」列为限制，与同文档后文「功能对齐」「数据工作流接入」章节矛盾。
  - 处理：改写为当前真实限制（复杂查询视图只读、CHECK/不支持对象、密码文件等），并指向本清单。
  - 结果（2026-12-20）：§5 第 3、4 条已改写，并在节首注明剩余待完善项见本清单。
- [x] **A5** `docs/access/requirements-and-design.md` §1/§2.6/§2.8/§5：早期「视图只读、无设计器、有限 DDL、记录页视图只读」等结论未在正文位置标注已被 §13 取代。
  - 处理：§1 增加阅读提示；§2.6 保留 UCanAccess JDBC 实测事实并补充 Jackcess 实现现状；§2.8 更新能力汇总中「表 DDL/视图/索引/设计器」行；§5 表格中视图右键、记录页与实现说明同步为当前行为。
  - 结果（2026-12-20）：以上 4 处均已修改（§2.8 同步 4 行能力与表说明支持、§5 同步 3 行表格与实现说明）。

## 二、健壮性核实与修复（行为层，需补测试）

- [x] **B1** 删表不清理 Jet 关系行：`MSysRelationships` 清理只发生在 `ShellAccessClient.executeSql` 的显式 `DROP TABLE IF EXISTS` 路径（`ShellAccessJetHelper.detachTableRelationships`），树右键删表（`dropTable`）与传输（`dropTableIfExists → dropTable`）均走纯 `DROP TABLE`。目标文件已有外键时「先删子表再删父表」可能复现 `Reference to missing table`。
  - 处理建议：把清理下沉到 `dropTable`（或覆写 `dropTableIfExists` 走清理路径），注意不破坏整表重建/删索引路径的连接释放时序。
  - 验收：新增真库用例（带外键两表，依次删子/父表均成功且重开文件无残留关系行），反向验证可精确失败。
  - 结果（2026-12-20）：`executeSql` 的 `DROP TABLE IF EXISTS` 清理抽为 `ShellAccessClient#detachTableRelationshipsBeforeDrop`（仅该路径保留）；实测 UCanAccess 5.4.0 普通 `DROP TABLE`（Persist2Jet.dropTable）已同步清理 `MSysRelationships` 的 `szObject/szReferencedObject` 行，且删表前先清理会在删表失败（依赖视图/约束）时提前破坏关系元数据，故 `dropTable` 保持直接执行（补充注释说明）。新增 `AccessClientIntegrationTest#dropTableClearsJetRelationshipsBeforeDroppingParent`：两组外键表经 `dropTable`/`dropTableIfExists` 删子再删父成功、重开无残留表、`detachTableRelationships` 返回 0。验证：定向 6 类 `37+10+12+5+6+1=71` 全绿。
- [x] **B2** 单表转储脚本重跑：`AccessDataDumpHandler.dumpTable(tableName, true)` 只输出 `DROP TABLE IF EXISTS`，不像整库转储先 `DROP VIEW IF EXISTS`；目标库若存在依赖该表的保存查询，UCanAccess 报 dependent objects exist。
  - 处理建议：单表转储前先输出依赖该表的视图 `DROP VIEW IF EXISTS`（或仅清理依赖视图）；考虑脚本恢复后是否重建这些视图（单表转储通常不含视图定义，至少保证不因依赖视图失败并在说明中写明）。
  - 验收：真库用例覆盖「表被视图依赖 → 执行单表转储脚本成功」。
  - 结果（2026-12-20）：`ShellAccessClient` 新增公开 `dependentViewNames(tableName)`（读 Jet 视图并求名称引用传递闭包，直接依赖在前、上层在后；`runWithDetachedDependentViews` 同步复用）；单表转储 `writeDependencies=true` 时按依赖层级逆序输出 `DROP VIEW IF EXISTS`、再 `DROP TABLE IF EXISTS`，表结构/数据/索引恢复后按正序 `dumpView` 重建依赖视图（脚本仍自包含，含间接依赖与无关视图隔离）。新增 `AccessDataWorkflowIntegrationTest#singleTableDumpDropsAndRestoresDependentViews`；反向验证（依赖列表置空）精确失败 `单表转储应输出间接依赖视图删除...`。
- [x] **B3** `ShellAccessTabPane.openViewRecord` 静默失败：`item.columns()` 异常被 `catch { return; }` 吞掉，点击损坏/复杂视图无提示、无反应。
  - 处理建议：弹 `MessageBox` 提示异常原因，或降级为只读记录页打开。
  - 验收：用例或手工验证异常时用户可见提示。
  - 结果（2026-12-20）：改为降级打开视图设计页 `openViewDesign(viewName[, root])`（对齐 SQLite `ShellSqliteTabPane.openViewRecord` 约定），避免点击无任何反馈且可直接查看/修正定义。新增 `ui/access/ShellAccessBrokenViewNavigationTest`（创建引用不存在表的 `broken_view`，断言打开后 `designViewName=broken_view` 且未新建记录页）；反向验证（关闭降级）精确失败 `expected:<broken_view> but was:<null>`。
- [x] **B4** 传输视图与转储不一致：`AccessDataTransportHandler.transportView` 要求 `source.getDefinition()` 非空并报「Source Access view does not exist」；`AccessDataDumpHandler.dumpView` 允许仅有 `createDefinition` 回退。
  - 处理建议：传输同样接受 `createDefinition` 或复用同一视图 DDL 生成逻辑。
  - 验收：仅有 `createDefinition` 的视图可传输。
  - 结果（2026-12-20）：`transportView` 在 `definition` 为空且 `createDefinition` 非空时经 `AccessSqlUtil.parseCreateView` 提取 SELECT 主体（或直接以 `SELECT ` 开头的原始文本），构造 `AccessView(name, definition)` 写入目标；新增 `AccessDataWorkflowIntegrationTest#transportViewAcceptsCreateDefinitionOnlyFallback`；反向验证（注释回退逻辑）精确失败 `仅 createDefinition 的视图应可传输`。
- [x] **B5** 受密码保护的 `.mdb/.accdb`：`ShellAccessConnManager.initConnection` 丢弃 `user/password`、`props` 为空，目前不支持（UCanAccess 支持 password 属性）。
  - 处理建议：属范围决策；如需支持，在 `ShellAccessConnConfig` 增加密码字段并传入连接属性，UI 连接表单同步 8 语言 i18n。
  - 验收：如实现，加解密文件真库用例；如不支持，在文档「范围外」明确列出。
  - 结果（2026-12-20）：确认属范围外，本轮不实现连接表单密码字段（UCanAccess 对加密库校验不严，不能作为安全边界；`ShellAccessHelper.connectionUrl` 仍允许在环境参数手写 `password=xxx`）。已在 `requirements-and-design.md` §3.2 与 `implementation-and-test-report.md` §5 第 7 条（及 §5 第 4 条）明确列出。

## 三、可选补充（锦上添花，非必须）

- [x] **C1** 主页信息补充：`shellAccessHomeTab.fxml` 仅产品/版本/文件路径/只读 4 项，SQLite 主页有 9 项。可加文件大小、文件格式（Jet/ACE，`.mdb/.accdb`）、文件修改时间；涉及 i18n 需同步 8 个资源包。
  - 结果（2026-12-20）：`shellAccessHomeTab.fxml` 在文件路径后新增「文件格式 / 文件大小 / 修改时间」3 项；`ShellAccessHomeTabController.initInfo` 经 `ShellAccessHelper.fileFormat(path)`（`.accdb`→`ACE (.accdb)`、`.mdb`→`Jet (.mdb)`）、`NumberUtil.formatSize(Files.size, 2)`、`DateHelper.formatDateTime(Files.getLastModifiedTime)` 填充（文件缺失时留空）；新增 i18n 键 `shell.access.fileFormat/fileSize/modifiedTime` 并同步 8 语言资源包（en/zh_CN/zh_TW/de/fr_FR/it_IT/ja_JP/ko_KR）。新增 `ui/access/ShellAccessHomeTabInfoTest` 与 `ShellAccessArchitectureTest#testHomeTabInfoFields`（含 8 语言键断言）；反向验证（临时置空 fileFormat）精确失败 `expected:<[ACE (.accdb)]> but was:<[]>`。
- [x] **C2** 文档口径复核：`requirements-and-design.md` §3.2「明确不在本期范围」与 `implementation-and-test-report.md` §5 第 7 条（Access 97、链接表、宏/模块/报表/窗体、加密安全边界、并发写隔离）保持一致；并在 §13 补充「复杂查询视图解析边界（UNION/CROSSTAB/参数查询/嵌套子查询/多 JOIN 仅取首个 joinIndex）」为已知限制（确认文档是否已覆盖）。
  - 结果（2026-12-20）：§3.2 已同步（表/视图/索引设计器与保存查询 CRUD 标注已由 §13 实现；保留函数/触发器设计器、动作查询、密码/加密管理、Access 97、链接表/宏/模块/报表/窗体、并发写隔离为非目标，与报告 §5 第 7 条一致）；§13.2 新增「已知限制（复杂视图解析边界）」条目（UNION/CROSSTAB/参数查询、嵌套子查询、多 JOIN 仅取首个 `joinIndex` 与 `updatableTable` 只读判定），与报告 §5 第 3 条一致。

## 已完成项记录

- 2026-12-20：A1–A5（文档与提示同步）、B1–B5（删表关系、单表转储依赖视图、损坏视图降级设计页、传输视图 `createDefinition` 回退、密码文件范围外）、C1（主页补文件格式/大小/修改时间）、C2（文档口径与复杂视图边界补充）全部完成，清单无未勾选项。
- 回归验证：`AccessClientIntegrationTest` 37 + `AccessDataWorkflowIntegrationTest` 10 + `ShellAccessArchitectureTest` 13 + `ShellDataExportWrapSelectedTest` 5 + `DataAdapterDefaultScopeTest` 6 + `ShellAccessBrokenViewNavigationTest` 1 + `ShellAccessHomeTabInfoTest` 1 = **73 项全绿**；B2/B3/B4/C1 均做过精确反向验证（失败于目标断言后恢复全绿）。
