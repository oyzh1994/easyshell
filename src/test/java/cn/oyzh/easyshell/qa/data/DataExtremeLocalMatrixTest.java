package cn.oyzh.easyshell.qa.data;

import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.h2.object.H2Routine;
import cn.oyzh.easyshell.h2.object.H2Trigger;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRoutine;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRoutineParam;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.qa.driver.HsqldbDriver;
import cn.oyzh.easyshell.qa.driver.SqliteDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;

/**
 * 数据转储 / 运行 SQL 极端矩阵（本地文件库 H2 / SQLite）。
 *
 * <p>所有场景都从 UI 使用的 {@link ShellDataAdapter} 入口创建处理器，断言落在真实库文件、
 * 真实转储文件和真实 SQL 文件上。方言不支持的对象通过矩阵显式 SKIP。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class DataExtremeLocalMatrixTest {

    @Test
    public void h2ExtremeDumpAndRun() throws Throwable {
        runLane("h2", "PUBLIC", "PUBLIC", new H2Driver(), new H2Driver(), false, true, true);
    }

    @Test
    public void hsqldbExtremeDumpAndRun() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        runLane("hsqldb", "PUBLIC", "PUBLIC", new HsqldbDriver(), new HsqldbDriver(), false, true, true);
    }

    @Test
    public void sqliteExtremeDumpAndRun() throws Throwable {
        try (AutoCloseable provider = SqliteDriver.useTestProvider()) {
            runLane("sqlite", "main", null, new SqliteDriver(), new SqliteDriver(), false, false, false);
        }
    }

    private static void runLane(String id, String scope, String schema,
                                DbDriver source, DbDriver target,
                                boolean escapeBackslash, boolean supportsSequence,
                                boolean supportsFunction) throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        Path work = Files.createTempDirectory("easyshell-data-extreme-" + id + "-");
        DbDriver openedSource = null;
        DbDriver openedTarget = null;
        DbDriver openedZooTarget = null;
        try {
            source.open();
            openedSource = source;
            target.open();
            openedTarget = target;
            ShellDataAdapter adapter = ShellDataAdapters.of(source.client());
            assertNotNull("data adapter is required", adapter);

            String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
            String table = DataExtremeSupport.TABLE + "_" + suffix;
            String other = DataExtremeSupport.OTHER_TABLE + "_" + suffix;
            DataExtremeSupport.createTable(source, schema, table, escapeBackslash);
            source.execute("CREATE TABLE " + DataExtremeSupport.qname(source, schema, other)
                    + " (ID INTEGER PRIMARY KEY)");
            source.execute("INSERT INTO " + DataExtremeSupport.qname(source, schema, other)
                    + " (ID) VALUES (99)");

            // 1. 极端值全量转储 -> 新库运行，逐值比对
            Path full = work.resolve("full.sql");
            ScenarioAssert.check(source, matrix, "extreme-value-dump-roundtrip", "dump", () -> {
                try {
                    DataExtremeSupport.dump(source, adapter, scope, full, table, (byte) 1, (byte) 0, 2);
                    String content = Files.readString(full);
                    ScenarioAssert.isTrue(content.contains("'" + DataExtremeSupport.EXTREME_TEXT.replace("'", "''") + "'")
                                    || content.contains(DataExtremeSupport.EXTREME_TEXT.replace("'", "''")),
                            "转储文件必须包含极端文本");
                } catch (Exception ex) {
                    throw new AssertionError(ex);
                }
            });
            ScenarioAssert.check(target, matrix, "extreme-value-dump-roundtrip", "run-and-verify", () -> {
                try {
                    DataExtremeSupport.run(target, adapter, scope, full, false);
                    DataExtremeSupport.assertExtremeValues(target, schema, table, !"sqlite".equals(id));
                    if ("sqlite".equals(id)) {
                        ScenarioAssert.skip(target, matrix, "extreme-value-dump-roundtrip",
                                "exact-decimal", "SQLite DECIMAL 存储为 REAL，高精度小数不可逐位保证");
                    }
                } catch (Exception ex) {
                    throw new AssertionError(ex);
                }
            });

            // 2. 仅结构转储不得写入记录
            Path structure = work.resolve("structure.sql");
            ScenarioAssert.check(source, matrix, "structure-only-dump", "no-records", () -> {
                try {
                    DataExtremeSupport.dump(source, adapter, scope, structure, table, (byte) 1, (byte) 1, 2);
                    String content = Files.readString(structure);
                    ScenarioAssert.isTrue(content.contains(table), "结构转储必须包含表定义");
                    ScenarioAssert.isTrue(!content.contains("前缀"),
                            "结构转储不得包含极端记录");
                } catch (Exception ex) {
                    throw new AssertionError(ex);
                }
            });

            // 3. 单表转储不能把旁表一起搬走
            Path single = work.resolve("single.sql");
            ScenarioAssert.check(source, matrix, "single-table-dump-isolation", "dump-single", () -> {
                try {
                    DataExtremeSupport.dump(source, adapter, scope, single, table, (byte) 2, (byte) 0, 2);
                    String content = Files.readString(single);
                    ScenarioAssert.isTrue(content.contains(table), "单表转储必须包含目标表");
                    ScenarioAssert.isTrue(!content.contains(other), "单表转储不得包含旁表");
                } catch (Exception ex) {
                    throw new AssertionError(ex);
                }
            });
            String isolatedTarget = "qa_isolated_" + suffix;
            target.execute("CREATE TABLE " + DataExtremeSupport.qname(target, schema, isolatedTarget)
                    + " (ID INTEGER PRIMARY KEY)");
            target.execute("INSERT INTO " + DataExtremeSupport.qname(target, schema, isolatedTarget)
                    + " (ID) VALUES (99)");
            ScenarioAssert.check(target, matrix, "single-table-dump-isolation", "keeps-existing-objects", () -> {
                try {
                    DataExtremeSupport.run(target, adapter, scope, single, false);
                    ScenarioAssert.equals("1", DataExtremeSupport.scalar(target,
                            "SELECT COUNT(*) AS V FROM "
                                    + DataExtremeSupport.qname(target, schema, isolatedTarget)),
                            "目标库已有对象不能被覆盖");
                    ScenarioAssert.equals("99", DataExtremeSupport.scalar(target,
                            "SELECT ID AS V FROM "
                                    + DataExtremeSupport.qname(target, schema, isolatedTarget)),
                            "目标库已有数据不能被覆盖");
                } catch (Exception ex) {
                    throw new AssertionError(ex);
                }
            });

            // 4. 对象族全量转储，验证目录与真实行为。使用独立空库，避免前序场景遗留对象导致中断。
            Path zoo = work.resolve("zoo.sql");
            createObjectZoo(source, schema, table, other, supportsFunction);
            DbDriver zooTarget = "sqlite".equals(id) ? new SqliteDriver() : "hsqldb".equals(id) ? new HsqldbDriver() : new H2Driver();
            zooTarget.open();
            openedZooTarget = zooTarget;
            ShellDataAdapter zooAdapter = ShellDataAdapters.of(zooTarget.client());
            assertNotNull("zoo data adapter is required", zooAdapter);
            ScenarioAssert.check(source, matrix, "object-zoo-full-dump", "dump", () -> {
                try {
                    DataExtremeSupport.dump(source, adapter, scope, zoo, table, (byte) 1, (byte) 0, 2);
                    String content = Files.readString(zoo);
                    ScenarioAssert.isTrue(content.contains("CREATE VIEW"),
                            "对象族转储必须包含视图 DDL");
                    ScenarioAssert.isTrue(content.contains("qa_view"),
                            "对象族转储必须包含当前视图名");
                } catch (Exception ex) {
                    throw new AssertionError(ex);
                }
            });
            ScenarioAssert.check(zooTarget, matrix, "object-zoo-full-dump", "objects-and-behavior", () -> {
                try {
                    DataExtremeSupport.run(zooTarget, zooAdapter, scope, zoo, false);
                    String view = "qa_view";
                    String index = "qa_idx";
                    String trigger = "qa_trg";
                    String audit = "qa_audit";
                    String sequence = "qa_seq";
                    String function = "qa_fn";
                    java.util.List<String> viewNames = zooAdapter.objects(zooTarget.client(), scope,
                            ShellDataObjectType.VIEW).stream()
                            .map(object -> object.getName())
                            .toList();
                    ScenarioAssert.isTrue(viewNames.contains(view),
                            "视图必须恢复: " + viewNames);
                    ScenarioAssert.isTrue(zooTarget.client().existIndex(
                                    zooTarget.client().index(null, schema, index)),
                            "索引必须恢复");
                    ScenarioAssert.isTrue(zooTarget.client().existTrigger(
                                    zooTarget.client().trigger(null, schema, trigger)),
                            "触发器必须恢复");
                    ScenarioAssert.equals("3", DataExtremeSupport.scalar(zooTarget,
                            "SELECT COUNT(*) AS V FROM "
                                    + DataExtremeSupport.qname(zooTarget, schema, view)),
                            "恢复后的视图必须可查询");
                    zooTarget.execute("INSERT INTO " + DataExtremeSupport.qname(zooTarget, schema, table)
                            + " (ID) VALUES (900)");
                    ScenarioAssert.equals("1", DataExtremeSupport.scalar(zooTarget,
                            "SELECT COUNT(*) AS V FROM "
                                    + DataExtremeSupport.qname(zooTarget, schema, audit)),
                            "恢复后的触发器必须写入审计表");
                    if (supportsSequence) {
                        assertNotNull("序列必须恢复", zooTarget.client().selectSequence(
                                new DBSequenceSelectParam(null, schema, sequence)));
                    } else {
                        ScenarioAssert.skip(zooTarget, matrix, "object-zoo-full-dump",
                                "sequence", "SQLite 无序列对象");
                    }
                    if (supportsFunction) {
                        assertNotNull("函数必须恢复", zooTarget.client().selectFunction(
                                new DBFunctionSelectParam(null, schema, function)));
                    } else {
                        ScenarioAssert.skip(zooTarget, matrix, "object-zoo-full-dump",
                                "function", "SQLite 函数不可持久化");
                    }
                } catch (Exception ex) {
                    throw new AssertionError(ex);
                }
            });

            // 5. BOM + CRLF + 字符串/注释内分号
            Path bom = work.resolve("bom.sql");
            String bomTable = "qa_bom_" + suffix;
            DataExtremeSupport.writeAdversarialScript(bom, target, schema, bomTable, escapeBackslash);
            ScenarioAssert.check(target, matrix, "run-sql-adversarial-bom-comments", "execute", () -> {
                try {
                    DataExtremeSupport.run(target, adapter, scope, bom, false);
                    ScenarioAssert.equals(
                            DataExtremeSupport.literal("字符串里的分号;与引号'和\"以及反斜杠\\", escapeBackslash)
                                    .substring(1, DataExtremeSupport.literal(
                                            "字符串里的分号;与引号'和\"以及反斜杠\\", escapeBackslash).length() - 1)
                                    .replace("''", "'").replace("\\\\", "\\"),
                            DataExtremeSupport.scalar(target, "SELECT "
                                    + target.quote("C_TEXT") + " AS V FROM "
                                    + DataExtremeSupport.qname(target, schema, bomTable)
                                    + " WHERE " + target.quote("ID") + " = 10"),
                            "字符串中的分隔符与引号必须原样落库");
                    ScenarioAssert.equals("2", DataExtremeSupport.scalar(target,
                            "SELECT COUNT(*) AS V FROM "
                                    + DataExtremeSupport.qname(target, schema, bomTable)),
                            "BOM/CRLF/注释脚本中的两条语句都必须执行");
                } catch (Exception ex) {
                    throw new AssertionError(ex);
                }
            });

            // 6/7. 中途错误 SQL 的停止与续跑
            String stopTable = "qa_stop_" + suffix;
            Path stop = work.resolve("stop.sql");
            DataExtremeSupport.writeErrorScript(stop, target, schema, stopTable);
            ScenarioAssert.check(target, matrix, "run-sql-error-stop", "stops-after-error", () -> {
                try {
                    DataExtremeSupport.run(target, adapter, scope, stop, false);
                } catch (Exception ex) {
                    throw new AssertionError("语句级错误应被处理器记录而非中断执行: " + ex);
                }
                ScenarioAssert.equals("1", DataExtremeSupport.scalar(target,
                        "SELECT COUNT(*) AS V FROM "
                                + DataExtremeSupport.qname(target, schema, stopTable)),
                        "错误前已缓存的批量插入必须保留");
            });
            String continueTable = "qa_continue_" + suffix;
            Path resume = work.resolve("continue.sql");
            DataExtremeSupport.writeErrorScript(resume, target, schema, continueTable);
            ScenarioAssert.check(target, matrix, "run-sql-error-continue", "resumes-after-error", () -> {
                try {
                    DataExtremeSupport.run(target, adapter, scope, resume, true);
                } catch (Exception ex) {
                    throw new AssertionError("continueWithErrors=true 不应中断: " + ex);
                }
                ScenarioAssert.equals("2", DataExtremeSupport.scalar(target,
                        "SELECT COUNT(*) AS V FROM "
                                + DataExtremeSupport.qname(target, schema, continueTable)),
                        "错误后的语句必须继续执行");
            });

            // 8. 千级批量脚本
            String largeTable = "qa_large_" + suffix;
            Path large = work.resolve("large.sql");
            DataExtremeSupport.writeLargeScript(large, target, schema, largeTable, 500);
            ScenarioAssert.check(target, matrix, "run-sql-large-batch", "500-inserts", () -> {
                try {
                    DataExtremeSupport.run(target, adapter, scope, large, false);
                    ScenarioAssert.equals("500", DataExtremeSupport.scalar(target,
                            "SELECT COUNT(*) AS V FROM "
                                    + DataExtremeSupport.qname(target, schema, largeTable)),
                            "批量插入必须全部落库");
                } catch (Exception ex) {
                    throw new AssertionError(ex);
                }
            });

            // 9. 空文件 / 纯注释文件
            Path empty = work.resolve("empty.sql");
            Files.writeString(empty, "\uFEFF-- only comment ;\r\n/* still comment */\n");
            ScenarioAssert.check(target, matrix, "run-sql-empty-file", "no-op", () -> {
                try {
                    DataExtremeSupport.run(target, adapter, scope, empty, false);
                } catch (Exception ex) {
                    throw new AssertionError("纯注释文件不应报错: " + ex);
                }
            });
        } finally {
            try {
                if (openedZooTarget != null) {
                    openedZooTarget.close();
                }
            } finally {
                try {
                    if (openedTarget != null) {
                        openedTarget.close();
                    }
                } finally {
                    if (openedSource != null) {
                        openedSource.close();
                    }
                }
            }
            System.out.println(matrix.render());
            assertFalse(matrix.failureSummary(), matrix.hasFailure());
            deleteQuietly(work);
        }
    }

    /**
     * 建对象族。H2 用客户端 API 建别名函数，SQLite 只建表/视图/索引/触发器。
     */
    private static void createObjectZoo(DbDriver driver, String schema, String table,
                                        String other, boolean supportsFunction) {
        String audit = "qa_audit";
        String view = "qa_view";
        String index = "qa_idx";
        String trigger = "qa_trg";
        String sequence = "qa_seq";
        String function = "qa_fn";
        driver.execute("DROP VIEW IF EXISTS " + DataExtremeSupport.qname(driver, schema, view));
        driver.execute("DROP TABLE IF EXISTS " + DataExtremeSupport.qname(driver, schema, audit));
        driver.execute("CREATE TABLE " + DataExtremeSupport.qname(driver, schema, audit)
                + " (ID INTEGER)");
        driver.execute("CREATE VIEW " + DataExtremeSupport.qname(driver, schema, view)
                + " AS SELECT ID FROM " + DataExtremeSupport.qname(driver, schema, table));
        driver.execute("CREATE INDEX " + DataExtremeSupport.qname(driver, schema, index)
                + " ON " + DataExtremeSupport.qname(driver, schema, table)
                + " (" + driver.quote("C_TEXT") + ")");
        if ("sqlite".equals(driver.id())) {
            driver.execute("CREATE TRIGGER " + DataExtremeSupport.qname(driver, schema, trigger)
                    + " AFTER INSERT ON " + DataExtremeSupport.qname(driver, schema, table)
                    + " BEGIN INSERT INTO " + DataExtremeSupport.qname(driver, schema, audit)
                    + " (ID) VALUES (1); END;");
        } else if ("hsqldb".equals(driver.id())) {
            driver.execute("CREATE TRIGGER " + DataExtremeSupport.qname(driver, schema, trigger)
                    + " AFTER INSERT ON " + DataExtremeSupport.qname(driver, schema, table)
                    + " FOR EACH STATEMENT BEGIN ATOMIC INSERT INTO "
                    + DataExtremeSupport.qname(driver, schema, audit) + " (ID) VALUES (1); END");
        } else {
            H2Trigger h2Trigger = new H2Trigger(trigger);
            h2Trigger.setSchema(schema);
            h2Trigger.setPolicy("AFTER INSERT");
            h2Trigger.setDefinition("INSERT INTO " + DataExtremeSupport.qname(driver, schema, audit)
                    + " (ID) VALUES (1);");
            driver.execute(h2Trigger.toCreateSql(table));
        }
        if ("h2".equals(driver.id())) {
            driver.execute("CREATE SEQUENCE " + DataExtremeSupport.qname(driver, schema, sequence)
                    + " START WITH 100 INCREMENT BY 2");
            if (supportsFunction) {
                H2Routine routine = new H2Routine();
                routine.setSchema(schema);
                routine.setName(function);
                routine.setDefinition("int qaFn(int x) { return x * 2; }");
                DBFunctionCreateParam<H2Routine> param = new DBFunctionCreateParam<>(null, schema);
                param.setFunction(routine);
                driver.client().createFunction(param);
            }
        } else if ("hsqldb".equals(driver.id())) {
            driver.execute("CREATE SEQUENCE " + DataExtremeSupport.qname(driver, schema, sequence)
                    + " START WITH 100 INCREMENT BY 2");
            if (supportsFunction) {
                HsqldbRoutine routine = new HsqldbRoutine();
                routine.setSchema(schema);
                routine.setName(function);
                routine.setType("FUNCTION");
                routine.setDefinition("RETURN 1;");
                HsqldbRoutineParam returnParam = new HsqldbRoutineParam();
                returnParam.setReturnParam(true);
                returnParam.setType("INTEGER");
                routine.setReturnParam(returnParam);
                DBFunctionCreateParam<HsqldbRoutine> param = new DBFunctionCreateParam<>(null, schema);
                param.setFunction(routine);
                driver.client().createFunction(param);
            }
        }
    }

    private static void deleteQuietly(Path root) {
        if (root == null || !Files.exists(root)) {
            return;
        }
        try (java.util.stream.Stream<Path> paths = Files.walk(root)) {
            paths.sorted(java.util.Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
        } catch (Exception ignored) {
        }
    }
}
