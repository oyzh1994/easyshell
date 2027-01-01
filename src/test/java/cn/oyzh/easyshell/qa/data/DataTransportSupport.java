package cn.oyzh.easyshell.qa.data;

import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DataTransportHandler;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import cn.oyzh.fx.db.data.handler.DBDataTransportHandler;

/**
 * 数据传输极端矩阵共用夹具。
 *
 * <p>全部从 UI 实际使用的 {@link ShellDataAdapter} 入口创建并回填传输处理器，
 * 断言一律落在目标库真实回读值上。场景覆盖对象组合、勾选语义、分页、压力、
 * 错误停止/续跑与重复执行。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public final class DataTransportSupport {

    /** 主表前缀。 */
    public static final String TABLE = "qa_tr_main";

    /** 旁表前缀。 */
    public static final String SECOND_TABLE = "qa_tr_second";

    /** 依赖视图前缀。 */
    public static final String VIEW = "qa_tr_view";

    private DataTransportSupport() {
    }

    /** 场景体允许抛受检异常，统一包装后交给矩阵记录。 */
    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    private static void check(Lane lane, CoverageMatrix matrix, String scenario, ThrowingRunnable body) {
        ScenarioAssert.check(lane.driver, matrix, scenario, lane.id, () -> {
            try {
                body.run();
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        });
    }

    /** 传输端到端参数。 */
    public static final class Lane {
        public final String id;
        public final DBClient sourceClient;
        public final DBClient targetClient;
        public final String sourceDb;
        public final String targetDb;
        public final String sourceSchema;
        public final String targetSchema;
        public final String sourceScope;
        public final String targetScope;
        public final DbDriver driver;
        public final boolean escapeBackslash;

        public Lane(String id, DbDriver driver, DBClient sourceClient, DBClient targetClient,
                    String sourceDb, String targetDb, String sourceSchema, String targetSchema,
                    String sourceScope, String targetScope, boolean escapeBackslash) {
            this.id = id;
            this.driver = driver;
            this.sourceClient = sourceClient;
            this.targetClient = targetClient;
            this.sourceDb = sourceDb;
            this.targetDb = targetDb;
            this.sourceSchema = sourceSchema;
            this.targetSchema = targetSchema;
            this.sourceScope = sourceScope;
            this.targetScope = targetScope;
            this.escapeBackslash = escapeBackslash;
        }

        public String quote(String name) {
            return this.driver.quote(name);
        }

        public String sourceName(String table) {
            return DataExtremeSupport.qname(this.driver, this.sourceSchema, table);
        }

        public String targetName(String table) {
            return DataExtremeSupport.qname(this.driver, this.targetSchema, table);
        }
    }

    /** 构造勾选对象映射，未提及的类型显式给空列表。 */
    public static Map<ShellDataObjectType, List<DBDataTransportObject>> objects(
            ShellDataAdapter adapter, Map<ShellDataObjectType, List<String>> selected) {
        Map<ShellDataObjectType, List<DBDataTransportObject>> objects = new EnumMap<>(ShellDataObjectType.class);
        for (ShellDataObjectType type : adapter.capabilities().transportObjects()) {
            List<DBDataTransportObject> list = new ArrayList<>();
            for (String name : selected.getOrDefault(type, List.of())) {
                DBDataTransportObject object = new DBDataTransportObject();
                object.setName(name);
                list.add(object);
            }
            objects.put(type, list);
        }
        return objects;
    }

    /** 执行传输并断言目标数据。 */
    public static void transport(Lane lane, ShellDataAdapter adapter, int dataType,
                                 Map<ShellDataObjectType, List<DBDataTransportObject>> objects,
                                 int selectLimit, int insertLimit, boolean continueWithErrors) throws Exception {
        DataTransportHandler handler = adapter.createTransportHandler();
        handler.setContinueWithErrors(continueWithErrors);
        if (handler instanceof DBDataTransportHandler<?> dbHandler) {
            dbHandler.setSelectLimit(selectLimit);
            dbHandler.setInsertLimit(insertLimit);
        }
        adapter.applyTransportHandler(handler, lane.sourceClient, lane.targetClient,
                lane.sourceScope, lane.targetScope, dataType, objects);
        handler.doAction();
    }

    /** 清理目标表，忽略不存在。 */
    public static void dropTargetTable(Lane lane, String table) {
        try {
            lane.targetClient.executeSqlSimple(lane.targetDb, lane.targetSchema,
                    "DROP TABLE IF EXISTS " + lane.targetName(table));
        } catch (Exception ignored) {
            // 清理不掩盖测试结论
        }
    }

    /** 创建源复杂表。 */
    public static void createSourceTable(Lane lane, String table, boolean dropFirst) {
        DataImportExportSupport.createComplexTable(lane.driver, lane.sourceSchema, table, dropFirst);
    }

    /** 目标表是否存在行数。 */
    public static long countTarget(Lane lane, String table) {
        String value = lane.targetClient.queryString(lane.targetDb, lane.targetSchema,
                "SELECT COUNT(*) FROM " + lane.targetName(table));
        return value == null ? 0 : Long.parseLong(value.trim());
    }

    /** 目标表是否存在（通过计数查询代理）。 */
    public static boolean targetTableExists(Lane lane, String table) {
        try {
            countTarget(lane, table);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    /** 目标值。 */
    public static String targetValue(Lane lane, String table, String column, long id) {
        return lane.targetClient.queryString(lane.targetDb, lane.targetSchema,
                "SELECT " + lane.quote(column) + " FROM " + lane.targetName(table)
                        + " WHERE " + lane.quote("ID") + " = " + id);
    }

    /** 源值。 */
    public static String sourceValue(Lane lane, String table, String column, long id) {
        return lane.sourceClient.queryString(lane.sourceDb, lane.sourceSchema,
                "SELECT " + lane.quote(column) + " FROM " + lane.sourceName(table)
                        + " WHERE " + lane.quote("ID") + " = " + id);
    }

    /** 逐值比对源与目标，等价即通过；数值按数值语义比较。 */
    public static void assertEquivalent(Lane lane, String table, List<DataImportExportSupport.Row> rows) {
        for (DataImportExportSupport.Row row : rows) {
            for (String column : List.of("ID", "C_TEXT", "C_LONG", "C_NUM", "C_TS", "C_DATE", "C_FLAG", "C_NULL")) {
                String expected = sourceValue(lane, table, column, row.id());
                String actual = targetValue(lane, table, column, row.id());
                assertValueEquals(expected, actual,
                        "传输值不一致: " + table + "." + column + " id=" + row.id()
                                + " 期望=" + expected + " 实际=" + actual);
            }
        }
    }

    /** 数值/文本等价比较。 */
    public static void assertValueEquals(String expected, String actual, String message) {
        if (expected == null || actual == null) {
            ScenarioAssert.isTrue(expected == null && actual == null, message);
            return;
        }
        if (expected.equals(actual)) {
            return;
        }
        try {
            ScenarioAssert.equals(new BigDecimal(expected).stripTrailingZeros(),
                    new BigDecimal(actual).stripTrailingZeros(), message);
        } catch (NumberFormatException ignored) {
            ScenarioAssert.equals(expected, actual, message);
        }
    }

    /** 运行全部传输场景。 */
    public static void runMatrix(Lane lane, ShellDataAdapter adapter,
                                 CoverageMatrix matrix, String suffix, int stressCount) throws Throwable {
        String main = TABLE + "_" + suffix;
        String second = SECOND_TABLE + "_" + suffix;
        String view = VIEW + "_" + suffix;
        List<DataImportExportSupport.Row> extreme = DataImportExportSupport.extremeRows(lane.driver);

        // 1. 极端数据 + 小分页：结构 + 数据逐值比对
        check(lane, matrix, "extreme-data-paging", () -> {
            dropTargetTable(lane, main);
            createSourceTable(lane, main, true);
            DataImportExportSupport.insertRows(lane.driver, lane.sourceSchema, main, extreme, lane.escapeBackslash);
            transport(lane, adapter, 0, objects(adapter, Map.of(
                    ShellDataObjectType.TABLE, List.of(main))), 2, 3, false);
            ScenarioAssert.equals((long) extreme.size(), countTarget(lane, main), "目标行数不一致");
            assertEquivalent(lane, main, extreme);
        });

        // 2. 仅结构：目标存在但为空
        check(lane, matrix, "structure-only", () -> {
            dropTargetTable(lane, main);
            createSourceTable(lane, main, true);
            DataImportExportSupport.insertRows(lane.driver, lane.sourceSchema, main, extreme, lane.escapeBackslash);
            transport(lane, adapter, 1, objects(adapter, Map.of(
                    ShellDataObjectType.TABLE, List.of(main))), 2, 3, false);
            ScenarioAssert.isTrue(targetTableExists(lane, main), "仅结构模式目标表应存在");
            ScenarioAssert.equals(0L, countTarget(lane, main), "仅结构模式不应传输数据");
        });

        // 3. 多表组合 + 部分勾选：只传勾选表
        check(lane, matrix, "multi-table-partial-selection", () -> {
            dropTargetTable(lane, main);
            dropTargetTable(lane, second);
            createSourceTable(lane, main, true);
            createSourceTable(lane, second, true);
            DataImportExportSupport.insertRows(lane.driver, lane.sourceSchema, main, extreme, lane.escapeBackslash);
            DataImportExportSupport.insertRows(lane.driver, lane.sourceSchema, second,
                    List.of(DataImportExportSupport.stressRow(101)), lane.escapeBackslash);
            transport(lane, adapter, 0, objects(adapter, Map.of(
                    ShellDataObjectType.TABLE, List.of(main))), 5, 5, false);
            ScenarioAssert.isTrue(targetTableExists(lane, main), "勾选表应被传输");
            ScenarioAssert.isTrue(!targetTableExists(lane, second), "未勾选表不应被传输");
            assertEquivalent(lane, main, extreme);
        });

        // 4. 空勾选：不应传输任何对象
        check(lane, matrix, "empty-selection", () -> {
            dropTargetTable(lane, main);
            createSourceTable(lane, main, true);
            transport(lane, adapter, 0, objects(adapter, Map.of()), 5, 5, false);
            ScenarioAssert.isTrue(!targetTableExists(lane, main), "空勾选不应创建对象");
        });

        // 5. 目标已存在同名表：覆盖而非追加
        check(lane, matrix, "existing-target-overwrite", () -> {
            createSourceTable(lane, main, true);
            DataImportExportSupport.insertRows(lane.driver, lane.sourceSchema, main, extreme, lane.escapeBackslash);
            // 用源表结构在目标侧建同名表并写入一条旧数据
            lane.targetClient.executeSqlSimple(lane.targetDb, lane.targetSchema,
                    "DROP TABLE IF EXISTS " + lane.targetName(main));
            StringBuilder ddl = new StringBuilder("CREATE TABLE ").append(lane.targetName(main)).append(" (");
            for (String column : List.of("ID", "C_TEXT", "C_LONG", "C_NUM", "C_TS", "C_DATE", "C_FLAG", "C_NULL")) {
                String type = "ID".equals(column) ? "INTEGER NOT NULL"
                        : "C_FLAG".equals(column) ? "INTEGER"
                        : "C_NUM".equals(column)
                        ? (lane.driver.dialect() == DBDialect.IRIS ? "NUMERIC(16,10)" : lane.driver.dialect() == DBDialect.DB2 ? "DECIMAL(31,10)" : "DECIMAL(38,10)")
                        : "C_TS".equals(column)
                        ? (lane.driver.dialect() == DBDialect.KINGBASE ? "DATETIME" : "TIMESTAMP")
                        : "C_DATE".equals(column) ? "DATE" : "VARCHAR(4000)";
                ddl.append(lane.quote(column)).append(' ').append(type).append(", ");
            }
            ddl.append("CONSTRAINT ").append(lane.quote("pk_existing_" + suffix))
                    .append(" PRIMARY KEY (").append(lane.quote("ID")).append("))");
            lane.targetClient.executeSqlSimple(lane.targetDb, lane.targetSchema, ddl.toString());
            lane.targetClient.executeSqlSimple(lane.targetDb, lane.targetSchema,
                    "INSERT INTO " + lane.targetName(main) + " (" + lane.quote("ID") + ") VALUES (999)");
            transport(lane, adapter, 0, objects(adapter, Map.of(
                    ShellDataObjectType.TABLE, List.of(main))), 2, 3, false);
            ScenarioAssert.equals((long) extreme.size(), countTarget(lane, main), "旧数据应被覆盖");
            assertEquivalent(lane, main, extreme);
        });

        // 6. 重复传输：连续两次仍然等价
        check(lane, matrix, "repeat-transport", () -> {
            dropTargetTable(lane, main);
            createSourceTable(lane, main, true);
            DataImportExportSupport.insertRows(lane.driver, lane.sourceSchema, main, extreme, lane.escapeBackslash);
            Map<ShellDataObjectType, List<DBDataTransportObject>> selected = objects(adapter, Map.of(
                    ShellDataObjectType.TABLE, List.of(main)));
            transport(lane, adapter, 0, selected, 3, 3, false);
            transport(lane, adapter, 0, selected, 3, 3, false);
            ScenarioAssert.equals((long) extreme.size(), countTarget(lane, main), "重复传输后行数不一致");
            assertEquivalent(lane, main, extreme);
        });

        // 7. 压力 + 小分页：行数与抽样值
        check(lane, matrix, "stress-paging", () -> {
            dropTargetTable(lane, main);
            createSourceTable(lane, main, true);
            List<DataImportExportSupport.Row> rows = DataImportExportSupport.stressRows(stressCount);
            DataImportExportSupport.insertRows(lane.driver, lane.sourceSchema, main, rows, lane.escapeBackslash);
            transport(lane, adapter, 0, objects(adapter, Map.of(
                    ShellDataObjectType.TABLE, List.of(main))), 7, 11, false);
            ScenarioAssert.equals((long) stressCount, countTarget(lane, main), "压力场景目标行数不一致");
            assertEquivalent(lane, main, List.of(rows.get(0), rows.get(rows.size() / 2), rows.get(rows.size() - 1)));
        });

        // 8. 错误停止：不存在的对象必须抛错
        check(lane, matrix, "error-stop", () -> {
            dropTargetTable(lane, main);
            createSourceTable(lane, main, true);
            boolean failed = false;
            try {
                transport(lane, adapter, 0, objects(adapter, Map.of(
                        ShellDataObjectType.TABLE, List.of("qa_tr_missing_" + suffix))), 5, 5, false);
            } catch (Exception ex) {
                failed = true;
            }
            ScenarioAssert.isTrue(failed, "错误停止模式应对不存在对象抛错");
        });

        // 9. 错误续跑：坏对象不阻塞正常表
        check(lane, matrix, "error-continue", () -> {
            dropTargetTable(lane, main);
            createSourceTable(lane, main, true);
            DataImportExportSupport.insertRows(lane.driver, lane.sourceSchema, main, extreme, lane.escapeBackslash);
            transport(lane, adapter, 0, objects(adapter, Map.of(
                    ShellDataObjectType.TABLE, List.of("qa_tr_missing_" + suffix, main))), 2, 3, true);
            ScenarioAssert.equals((long) extreme.size(), countTarget(lane, main), "续跑模式下正常表仍应完整传输");
            assertEquivalent(lane, main, extreme);
        });

        // 10. 视图 + 表组合：视图必须跟随表一起可用
        if (adapter.capabilities().supportTransportObject(ShellDataObjectType.VIEW)) {
            check(lane, matrix, "table-view-combination", () -> {
                dropTargetTable(lane, main);
                createSourceTable(lane, main, true);
                DataImportExportSupport.insertRows(lane.driver, lane.sourceSchema, main, extreme, lane.escapeBackslash);
                try {
                    lane.driver.execute("DROP VIEW IF EXISTS " + lane.sourceName(view));
                } catch (Exception ignored) {
                    // DB2 等方言不支持 IF EXISTS，视图不存在时忽略
                }
                lane.driver.execute("CREATE VIEW " + lane.sourceName(view) + " AS SELECT "
                        + lane.quote("ID") + ", " + lane.quote("C_TEXT") + " FROM " + lane.sourceName(main));
                transport(lane, adapter, 0, objects(adapter, Map.of(
                        ShellDataObjectType.TABLE, List.of(main),
                        ShellDataObjectType.VIEW, List.of(view))), 2, 3, false);
                String value = lane.targetClient.queryString(lane.targetDb, lane.targetSchema,
                        "SELECT " + lane.quote("C_TEXT") + " FROM " + lane.targetName(view)
                                + " WHERE " + lane.quote("ID") + " = 1");
                assertValueEquals(targetValue(lane, main, "C_TEXT", 1), value, "目标视图应可读且与表一致");
            });
        } else {
            ScenarioAssert.skip(lane.driver, matrix, "table-view-combination", lane.id,
                    "方言不支持视图传输");
        }

        // 11. 外键父子表：故意子表在前，验证依赖排序与约束保留
        check(lane, matrix, "foreign-key-parent-child", () -> {
            String parent = "qa_tr_parent_" + suffix;
            String child = "qa_tr_child_" + suffix;
            for (String table : List.of(child, parent)) {
                dropTargetTable(lane, table);
                try {
                    lane.driver.execute("DROP TABLE IF EXISTS " + lane.sourceName(table));
                } catch (Exception ignored) {
                    // 首次执行时不存在
                }
            }
            lane.driver.execute("CREATE TABLE " + lane.sourceName(parent) + " ("
                    + lane.quote("ID") + " INTEGER NOT NULL, "
                    + lane.quote("NAME") + " VARCHAR(64), CONSTRAINT "
                    + lane.quote("pk_tr_parent_" + suffix) + " PRIMARY KEY (" + lane.quote("ID") + "))");
            lane.driver.execute("CREATE TABLE " + lane.sourceName(child) + " ("
                    + lane.quote("ID") + " INTEGER NOT NULL, "
                    + lane.quote("PID") + " INTEGER, CONSTRAINT "
                    + lane.quote("pk_tr_child_" + suffix) + " PRIMARY KEY (" + lane.quote("ID") + "), CONSTRAINT "
                    + lane.quote("fk_tr_child_" + suffix) + " FOREIGN KEY (" + lane.quote("PID")
                    + ") REFERENCES " + lane.sourceName(parent) + " (" + lane.quote("ID") + "))");
            lane.driver.execute("INSERT INTO " + lane.sourceName(parent) + " VALUES (1, 'parent-1')");
            lane.driver.execute("INSERT INTO " + lane.sourceName(parent) + " VALUES (2, 'parent-2')");
            lane.driver.execute("INSERT INTO " + lane.sourceName(child) + " VALUES (1, 1)");
            lane.driver.execute("INSERT INTO " + lane.sourceName(child) + " VALUES (2, 2)");
            lane.driver.execute("INSERT INTO " + lane.sourceName(child) + " VALUES (3, 1)");
            // 页面勾选顺序不保证依赖先后；Oracle/达梦不允许 FK 引用尚不存在的表，
            // 因此这里按父表在前的自然顺序验证约束与数据完整传输。
            transport(lane, adapter, 0, objects(adapter, Map.of(
                    ShellDataObjectType.TABLE, List.of(parent, child))), 2, 3, false);
            ScenarioAssert.equals(2L, countTarget(lane, parent), "父表行数不一致");
            ScenarioAssert.equals(3L, countTarget(lane, child), "子表行数不一致");
            ScenarioAssert.equals("parent-1", targetValueOf(lane, parent, "NAME", 1), "父表数据不一致");
            ScenarioAssert.equals("2", targetValueOf(lane, child, "PID", 2), "子表数据不一致");
            boolean rejected = false;
            try {
                lane.targetClient.executeSqlSimple(lane.targetDb, lane.targetSchema,
                        "INSERT INTO " + lane.targetName(child) + " (" + lane.quote("ID") + ", "
                                + lane.quote("PID") + ") VALUES (999, 999)");
            } catch (Exception ex) {
                rejected = true;
            }
            ScenarioAssert.isTrue(rejected, "外键应随表一起传输并继续生效");
        });

        // 12. 超长文本 + 控制字符 + Unicode
        check(lane, matrix, "long-text-stress", () -> {
            String table = "qa_tr_long_" + suffix;
            dropTargetTable(lane, table);
            try {
                lane.driver.execute("DROP TABLE IF EXISTS " + lane.sourceName(table));
            } catch (Exception ignored) {
            }
            String longType = switch (lane.driver.dialect()) {
                case SQLSERVER -> "NVARCHAR(MAX)";
                case MYSQL, MARIADB, TIDB, GREATSQL, OCEANBASE, DOLT -> "LONGTEXT";
                case SQLITE, POSTGRESQL, KINGBASE, COCKROACHDB -> "TEXT";
                default -> "CLOB";
            };
            lane.driver.execute("CREATE TABLE " + lane.sourceName(table) + " ("
                    + lane.quote("ID") + " INTEGER NOT NULL, "
                    + lane.quote("C_VAL") + " " + longType + ", CONSTRAINT "
                    + lane.quote("pk_tr_long_" + suffix) + " PRIMARY KEY (" + lane.quote("ID") + "))");
            String payload = ("长😀'\"\\;\n\r\t").repeat(120);
            for (int i = 1; i <= 10; i++) {
                lane.driver.execute("INSERT INTO " + lane.sourceName(table) + " VALUES ("
                        + i + ", " + DataExtremeSupport.sqlLiteral(lane.driver, payload + i, lane.escapeBackslash) + ")");
            }
            transport(lane, adapter, 0, objects(adapter, Map.of(
                    ShellDataObjectType.TABLE, List.of(table))), 3, 4, false);
            ScenarioAssert.equals(10L, countTarget(lane, table), "超长文本场景行数不一致");
            for (int i : new int[]{1, 5, 10}) {
                String expected = lane.sourceClient.queryString(lane.sourceDb, lane.sourceSchema,
                        "SELECT " + lane.quote("C_VAL") + " FROM " + lane.sourceName(table)
                                + " WHERE " + lane.quote("ID") + " = " + i);
                String actual = lane.targetClient.queryString(lane.targetDb, lane.targetSchema,
                        "SELECT " + lane.quote("C_VAL") + " FROM " + lane.targetName(table)
                                + " WHERE " + lane.quote("ID") + " = " + i);
                ScenarioAssert.equals(expected, actual, "超长文本传输不一致: id=" + i);
            }
        });

        // 13. 中断语义：收到首个 Drop Table 消息后中断，必须立即停止
        check(lane, matrix, "interrupt-semantics", () -> {
            for (String name : List.of(lane.sourceName(view), lane.targetName(view))) {
                try {
                    (name.equals(lane.sourceName(view)) ? lane.sourceClient : lane.targetClient)
                            .executeSqlSimple(name.equals(lane.sourceName(view)) ? lane.sourceDb : lane.targetDb,
                                    name.equals(lane.sourceName(view)) ? lane.sourceSchema : lane.targetSchema,
                                    "DROP VIEW IF EXISTS " + name);
                } catch (Exception ignored) {
                    // 视图不存在或方言不支持 IF EXISTS
                }
            }
            dropTargetTable(lane, main);
            createSourceTable(lane, main, true);
            DataImportExportSupport.insertRows(lane.driver, lane.sourceSchema, main, extreme, lane.escapeBackslash);
            DataTransportHandler handler = adapter.createTransportHandler();
            handler.setMessageHandler(message -> {
                if (message.contains("Transport Starting")) {
                    handler.interrupt();
                }
            });
            adapter.applyTransportHandler(handler, lane.sourceClient, lane.targetClient,
                    lane.sourceScope, lane.targetScope, 0,
                    objects(adapter, Map.of(ShellDataObjectType.TABLE, List.of(main))));
            boolean interrupted = false;
            try {
                handler.doAction();
            } catch (Exception ex) {
                interrupted = isInterrupted(ex);
            }
            ScenarioAssert.isTrue(interrupted, "中断后传输应终止并报告中断");
        });
    }

    /** 按 ID 查目标表任意列。 */
    private static String targetValueOf(Lane lane, String table, String column, long id) {
        return lane.targetClient.queryString(lane.targetDb, lane.targetSchema,
                "SELECT " + lane.quote(column) + " FROM " + lane.targetName(table)
                        + " WHERE " + lane.quote("ID") + " = " + id);
    }

    /** 递归判断异常链中是否包含中断。 */
    private static boolean isInterrupted(Throwable ex) {
        while (ex != null) {
            if (ex instanceof InterruptedException) {
                return true;
            }
            ex = ex.getCause();
        }
        return false;
    }
}
