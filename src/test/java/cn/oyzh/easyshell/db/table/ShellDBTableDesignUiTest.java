package cn.oyzh.easyshell.db.table;

import cn.oyzh.easyshell.db.table.ShellDBTableDesignData;
import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTabController;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableOptions;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 统一表设计页的 FXML、方言映射、能力矩阵与历史文件守卫测试。
 *
 * @author oyzh
 * @since 2026-12-11
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class ShellDBTableDesignUiTest {

    @BeforeClass
    public static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 统一设计页可加载
     */
    @Test
    public void unifiedDesignFxmlLoads() throws Throwable {
        FXMLResult result = runOnFx(() -> FXMLLoaderExt.loadFromUrl("/tabs/db/table/shellDBTableDesignTab.fxml"));
        assertNotNull(result.getNode());
        assertTrue(result.getController() instanceof ShellDBTableDesignTabController);
    }

    /**
     * 九方言表选项面板均可动态加载
     */
    @Test
    public void dialectOptionsPanelsLoad() throws Throwable {
        for (String db : dialectNames()) {
            String path = optionPath(db);
            FXMLResult result = runOnFx(() -> FXMLLoaderExt.loadFromUrl(path));
            assertNotNull(path, result.getNode());
            assertTrue(path, result.getController() instanceof ShellDBTableOptions);
        }
    }

    /**
     * 方言映射齐全，九种 JDBC 方言都提供了选项面板和字段额外信息页
     */
    @Test
    public void dialectFxmlMappingsAreComplete() throws Exception {
        String source = Files.readString(Paths.get("src/main/java/cn/oyzh/easyshell/trees/db/ShellDBTreeItem.java"));
        for (String db : dialectNames()) {
            assertTrue(db, source.contains("\"" + optionPath(db) + "\""));
            assertTrue(db, source.contains("\"" + extraPath(db) + "\""));
            Files.isRegularFile(Paths.get("src/main/resources" + optionPath(db)));
            assertTrue(optionPath(db) + " 资源缺失", Files.isRegularFile(Paths.get("src/main/resources" + optionPath(db))));
            assertTrue(extraPath(db) + " 资源缺失", Files.isRegularFile(Paths.get("src/main/resources" + extraPath(db))));
        }
    }

    /**
     * 按现有设计 + 真实能力保留/隐藏列：PG 支持索引条件与注释，SQLite 支持条件但不支持索引注释
     */
    @Test
    public void columnVisibilityFollowsDialect() {
        ShellTableTarget pg = target(DBDialect.POSTGRESQL);
        assertTrue("PG 应显示索引条件列", pg.showIndexWhere());
        assertTrue("PG 应显示索引注释列", pg.showIndexComment());
        assertTrue("PG 应显示索引方式列", pg.showIndexMethod());
        assertFalse("PG 不应显示索引类型列", pg.showIndexType());
        assertTrue("PG 应显示外键引用库列", pg.showForeignKeyDatabase());

        ShellTableTarget sqlite = target(DBDialect.SQLITE);
        assertTrue("SQLite 应显示索引条件列", sqlite.showIndexWhere());
        assertFalse("SQLite 不应显示索引注释列", sqlite.showIndexComment());
        assertFalse("SQLite 不应显示字段小数位列", sqlite.showColumnDigits());
        assertTrue("SQLite 应显示字段注释列（最大公约数）", sqlite.showColumnComment());
        assertFalse("SQLite 不应显示外键引用库列", sqlite.showForeignKeyDatabase());

        ShellTableTarget h2 = target(DBDialect.H2);
        assertTrue("H2 应显示索引类型列", h2.showIndexType());
        assertFalse("H2 不应显示索引条件列", h2.showIndexWhere());
        assertTrue("H2 应显示字段唯一列", h2.showColumnUnique());

        ShellTableTarget mysql = target(DBDialect.MYSQL);
        assertTrue("MySQL 应显示索引类型列", mysql.showIndexType());
        assertTrue("MySQL 应显示索引方式列", mysql.showIndexMethod());
        assertFalse("MySQL 不应显示索引条件列", mysql.showIndexWhere());
    }

    /**
     * H2/SQLite 表级约束合并进选项面板
     */
    @Test
    public void h2AndSqliteConstraintsMovedToOptions() throws Exception {
        for (String db : List.of("h2", "sqlite")) {
            String path = optionPath(db);
            String source = Files.readString(Paths.get("src/main/resources" + path));
            assertTrue(path + " 应包含表级约束输入框", source.contains("fx:id=\"constraints\""));
            assertFalse(path + " 不应再是空选项面板", source.length() < 1000);
        }
        String sqlite = Files.readString(Paths.get("src/main/resources" + optionPath("sqlite")));
        assertTrue("SQLite 应保留 withoutRowid", sqlite.contains("fx:id=\"withoutRowid\""));
        assertTrue("SQLite 应保留 strict", sqlite.contains("fx:id=\"strict\""));
    }

    /**
     * 表设计事件必须按公共 Target + 方言隔离
     */
    @Test
    public void designEventsAreDialectIsolated() throws Exception {
        for (String path : tabPanePaths()) {
            String source = Files.readString(Paths.get(path));
            int start = source.indexOf("void onTableDesign(");
            assertTrue(path + " 缺少 onTableDesign", start >= 0);
            int end = source.indexOf("\n    }", start);
            assertTrue(path + " 的 onTableDesign 结构异常", end > start);
            String method = source.substring(start, end);
            assertTrue(path + " 的 onTableDesign 未按方言隔离",
                    method.contains("target.getDialect() != this.getDialect()"));
            assertTrue(path + " 应改用统一表设计页", source.contains("ShellDBTableDesignTab"));
        }
    }

    /**
     * 作用域清理已纳入统一表设计页
     */
    @Test
    public void scopeTabUtilCleansUnifiedTableDesignTab() throws Exception {
        String source = Files.readString(Paths.get(
                "src/main/java/cn/oyzh/easyshell/tabs/db/ShellDBScopeTabUtil.java"));
        assertTrue(source.contains("ShellDBTableDesignTab tableTab"));
        assertTrue(source.contains("target == dbItem"));
        assertTrue(source.contains("sameScope(tableTab.scope(), scope)"));
    }

    /**
     * 旧方言表设计页 Java/FXML 必须原路径全文注释保留
     */
    @Test
    public void legacyDesignFilesRemainFullyCommented() throws Exception {
        for (String db : dialectNames()) {
            String name = className(db);
            for (String suffix : List.of("TableDesignTab", "TableDesignTabController")) {
                String path = "src/main/java/cn/oyzh/easyshell/tabs/" + db + "/table/Shell"
                        + name + suffix + ".java";
                assertCommented(path, "//");
            }
            String fxml = "src/main/resources/tabs/" + db + "/table/shell" + name + "TableDesignTab.fxml";
            assertCommented(fxml, "<!--");
        }
    }

    private static void assertCommented(String path, String prefix) throws Exception {
        assertTrue("方言旧文件缺失: " + path, Files.isRegularFile(Paths.get(path)));
        for (String line : Files.readAllLines(Paths.get(path))) {
            if (line.isBlank()) {
                continue;
            }
            assertTrue("文件未全文注释: " + path + " -> " + line, line.stripLeading().startsWith(prefix));
        }
    }

    private static List<String> dialectNames() {
        return List.of("mysql", "mariadb", "postgresql", "oracle", "sqlserver",
                "db2", "dameng", "h2", "sqlite");
    }

    private static String className(String db) {
        return switch (db) {
            case "mysql" -> "Mysql";
            case "mariadb" -> "Mariadb";
            case "postgresql" -> "Postgresql";
            case "oracle" -> "Oracle";
            case "sqlserver" -> "SqlServer";
            case "db2" -> "Db2";
            case "dameng" -> "Dameng";
            case "h2" -> "H2";
            case "sqlite" -> "Sqlite";
            default -> throw new IllegalArgumentException(db);
        };
    }

    private static String optionPath(String db) {
        return "/tabs/" + db + "/table/shell" + className(db) + "TableOptions.fxml";
    }

    private static String extraPath(String db) {
        return "/tabs/" + db + "/table/shell" + className(db) + "TableColumnExtra.fxml";
    }

    private static List<String> tabPanePaths() {
        return List.of(
                "src/main/java/cn/oyzh/easyshell/tabs/mysql/ShellMysqlTabPane.java",
                "src/main/java/cn/oyzh/easyshell/tabs/mariadb/ShellMariadbTabPane.java",
                "src/main/java/cn/oyzh/easyshell/tabs/postgresql/ShellPostgresqlTabPane.java",
                "src/main/java/cn/oyzh/easyshell/tabs/oracle/ShellOracleTabPane.java",
                "src/main/java/cn/oyzh/easyshell/tabs/sqlserver/ShellSqlServerTabPane.java",
                "src/main/java/cn/oyzh/easyshell/tabs/db2/ShellDb2TabPane.java",
                "src/main/java/cn/oyzh/easyshell/tabs/dameng/ShellDamengTabPane.java",
                "src/main/java/cn/oyzh/easyshell/tabs/h2/ShellH2TabPane.java",
                "src/main/java/cn/oyzh/easyshell/tabs/sqlite/ShellSqliteTabPane.java"
        );
    }

    private static <T> T runOnFx(Callable<T> task) throws Throwable {
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                result.set(task.call());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("JavaFX task timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
        return result.get();
    }

    private static ShellTableTarget target(DBDialect dialect) {
        return new TestTarget(dialect);
    }

    /**
     * 仅提供方言与契约最小实现的测试目标
     */
    private static class TestTarget implements ShellTableTarget {

        private final DBDialect dialect;

        private TestTarget(DBDialect dialect) {
            this.dialect = dialect;
        }

        @Override
        public DBDialect getDialect() {
            return this.dialect;
        }

        @Override
        public ShellBaseClient client() {
            return null;
        }

        @Override
        public String dbName() {
            return "db";
        }

        @Override
        public String schema() {
            return "schema";
        }

        @Override
        public String connectName() {
            return "connect";
        }

        @Override
        public ShellDBTablesTreeItem getTableTypeChild() {
            return null;
        }

        @Override
        public String tableOptionsFxml() {
            return null;
        }

        @Override
        public String tableColumnExtraFxml() {
            return null;
        }

        @Override
        public DBTable newTable() {
            return null;
        }

        @Override
        public DBColumn newColumn() {
            return null;
        }

        @Override
        public DBIndex newIndex() {
            return null;
        }

        @Override
        public DBForeignKey newForeignKey() {
            return null;
        }

        @Override
        public DBTrigger newTrigger() {
            return null;
        }

        @Override
        public DBCheck newCheck() {
            return null;
        }

        @Override
        public void initDesignIndex(DBIndex index, List columns, String tableName) {
        }

        @Override
        public void initDesignForeignKey(DBForeignKey foreignKey, List columns, String tableName) {
        }

        @Override
        public void initDesignTrigger(DBTrigger trigger, String tableName) {
        }

        @Override
        public void loadDesignData(ShellDBTableDesignData data, String tableName) {
        }
    }
}
