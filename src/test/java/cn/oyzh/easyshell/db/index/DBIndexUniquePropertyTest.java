package cn.oyzh.easyshell.db.index;
import cn.oyzh.easyshell.sqlite.object.SQLiteIndex;
import cn.oyzh.easyshell.db.ShellDBModelUtil;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.trigger.DBTriggers;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.easyshell.dameng.object.DamengColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.dameng.generator.table.DamengTableCreateSqlGenerator;
import cn.oyzh.easyshell.dameng.object.DamengIndex;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.mariadb.object.MariadbIndex;
import cn.oyzh.easyshell.mysql.object.MysqlColumn;
import cn.oyzh.easyshell.mysql.generator.table.MysqlTableCreateSqlGenerator;
import cn.oyzh.easyshell.mysql.object.MysqlIndex;
import cn.oyzh.easyshell.mysql.object.MysqlTable;
import cn.oyzh.easyshell.oracle.object.OracleIndex;
import cn.oyzh.easyshell.postgresql.object.PostgresqlIndex;
import cn.oyzh.easyshell.sqlserver.object.SqlServerIndex;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;

/**
 * 各数据库索引唯一属性测试。
 */
public class DBIndexUniquePropertyTest {

    /**
     * 测试MysqlUniqueIsIndependentFrom索引类型
     */
    @Test
    public void testMysqlUniqueIsIndependentFromIndexType() {
        MysqlIndex index = new MysqlIndex();
        index.setType("FULLTEXT");
        index.setMethod("HASH");
        index.setUnique(true);

        assertTrue(index.isUnique());
        assertEquals("FULLTEXT", index.typeName());
        assertEquals("HASH", index.getMethod());

        index.setUnique(false);
        assertFalse(index.isUnique());
        assertEquals("FULLTEXT", index.typeName());
        assertEquals("HASH", index.getMethod());

        MysqlIndex legacy = new MysqlIndex();
        legacy.setType("UNIQUE");
        legacy.setMethod("BTREE");
        assertTrue(legacy.isUnique());
        assertEquals("NORMAL", legacy.getType());
        assertEquals("BTREE", legacy.getMethod());
    }

    /**
     * 测试MysqlDefinitionKeepsUniqueStrong类型
     */
    @Test
    public void testMysqlDefinitionKeepsUniqueAndStrongType() {
        MysqlTable table = new MysqlTable();
        table.setDbName("demo");
        table.setName("item");

        MysqlColumn column = new MysqlColumn("name");
        column.setType("VARCHAR");
        column.setSize(100);

        MysqlIndex index = new MysqlIndex();
        index.setName("idx_item_name");
        index.setCreated(true);
        index.type("FULLTEXT", 0);
        index.addColumn("name", 0);

        DBTableCreateParam<MysqlTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(List.of(column)));
        param.setIndexes(DBIndexs.of(List.of(index)));
        param.setForeignKeys(new DBForeignKeys<>());
        param.setChecks(new DBChecks<>());
        param.setTriggers(new DBTriggers<>());

        String sql = DBTableCreateSqlGenerator.generateSqlSingle(param, MysqlTableCreateSqlGenerator.class);
        assertTrue(sql, sql.contains("UNIQUE FULLTEXT INDEX"));
    }

    /**
     * 测试OtherDatabasesKeepUnique方法Independent
     */
    @Test
    public void testOtherDatabasesKeepUniqueAndMethodIndependent() {
        MariadbIndex mariadb = new MariadbIndex();
        mariadb.type("HASH", 0);
        assertTrue(mariadb.isUnique());
        assertEquals("HASH", mariadb.methodName());

        OracleIndex oracle = new OracleIndex();
        oracle.type("BITMAP", 0);
        assertTrue(oracle.isUnique());
        assertEquals("BITMAP", oracle.methodName());

        PostgresqlIndex postgresql = new PostgresqlIndex();
        postgresql.type("HASH", 0);
        assertTrue(postgresql.isUnique());
        assertEquals("HASH", postgresql.methodName());

        SqlServerIndex sqlServer = new SqlServerIndex();
        sqlServer.type("BTREE", 0);
        sqlServer.setMethod("CLUSTERED");
        assertTrue(sqlServer.isUnique());
        assertEquals("CLUSTERED", sqlServer.methodName());

        DamengIndex dameng = new DamengIndex();
        dameng.type("HASH", 0);
        assertTrue(dameng.isUnique());
        assertEquals("HASH", dameng.methodName());
    }

    /**
     * 测试DamengSpecial索引MethodsArePreserved
     */
    @Test
    public void testDamengSpecialIndexMethodsArePreserved() {
        DamengIndex bitmap = new DamengIndex();
        bitmap.type("BITMAP", 1);
        assertFalse(bitmap.isUnique());
        assertEquals("BITMAP", bitmap.methodName());
        assertEquals("BITMAP", bitmap.methodPrefix());

        DamengIndex function = new DamengIndex();
        function.type("FUNCTION-BASED NORMAL", 1);
        assertEquals("FUNCTION", function.methodName());
        assertEquals("", function.methodPrefix());

        DamengTable table = new DamengTable();
        table.setSchema("DEMO");
        table.setName("ITEM");

        DamengColumn column = new DamengColumn("STATUS");
        column.setType("INT");

        bitmap.setName("IDX_ITEM_STATUS");
        bitmap.setCreated(true);
        bitmap.addColumn("STATUS");

        DBTableCreateParam<DamengTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(List.of(column)));
        param.setIndexes(DBIndexs.of(List.of(bitmap)));
        param.setForeignKeys(new DBForeignKeys<>());
        param.setChecks(new DBChecks<>());
        param.setTriggers(new DBTriggers<>());

        String sql = DBTableCreateSqlGenerator.generateSqlSingle(param, DamengTableCreateSqlGenerator.class);
        assertTrue(sql, sql.contains("CREATE BITMAP INDEX"));
    }

    /**
     * 测试复制DoesNotMarkUnique索引AsChanged
     */
    @Test
    public void testCopyDoesNotMarkUniqueIndexAsChanged() {
        MysqlIndex source = new MysqlIndex();
        source.setName("idx_item");
        source.setType("UNIQUE");
        source.setMethod("BTREE");
        source.addColumn("id", 0);

        MysqlIndex control = ShellDBModelUtil.copyOf(source);
        assertTrue(control.isUnique());
        assertEquals("NORMAL", control.getType());
        assertEquals("BTREE", control.getMethod());
        assertFalse(control.isChanged());
    }

    /**
     * 测试SqliteUniqueToggleRebuildsDefinition
     */
    @Test
    public void testSqliteUniqueToggleRebuildsDefinition() {
        SQLiteIndex index = new SQLiteIndex();
        index.setName("idx_item");
        index.setTableName("item");
        index.setDefinition("CREATE UNIQUE INDEX idx_item ON item (id);");

        assertTrue(index.isUnique());
        assertEquals("NORMAL", index.getIndexType());
        index.setUnique(false);
        assertFalse(index.isUnique());
        assertTrue(index.getDefinition().startsWith("CREATE INDEX"));
        index.setUnique(true);
        assertTrue(index.isUnique());
        assertTrue(index.getDefinition().startsWith("CREATE UNIQUE INDEX"));
    }

    /**
     * 测试索引DesignExposesUniqueAsCheckbox列
     *
     * @throws Exception 异常
     */
    @Test
    public void testIndexDesignExposesUniqueAsCheckboxColumn() throws Exception {
        String[] dialects = {"mysql", "mariadb", "oracle", "postgresql", "sqlserver", "dameng", "sqlite"};
        for (String dialect : dialects) {
            String design = switch (dialect) {
                case "sqlserver" -> "shellSqlServerTableDesignTab.fxml";
                case "sqlite" -> "shellSqliteTableDesignTab.fxml";
                default -> "shell" + Character.toUpperCase(dialect.charAt(0)) + dialect.substring(1)
                        + "TableDesignTab.fxml";
            };
            String fxml = Files.readString(Path.of("src/main/resources/tabs", dialect, "table", design));
            String indexFxml = fxml.substring(fxml.indexOf("fx:id=\"indexTable\""));
            assertTrue(dialect, indexFxml.contains("valueName=\"uniqueControl\""));
            assertTrue(dialect, indexFxml.contains("%shell.index.unique"));
            boolean hasIndexType = "mysql".equals(dialect) || "mariadb".equals(dialect);
            assertEquals(dialect, hasIndexType, indexFxml.contains("valueName=\"typeControl\""));
            assertEquals(dialect, !"sqlite".equals(dialect), indexFxml.contains("valueName=\"methodControl\""));
        }
    }

    /**
     * 测试OnlyMysqlDialectsKeepIndependent索引类型
     *
     * @throws Exception 异常
     */
    @Test
    public void testOnlyMysqlDialectsKeepIndependentIndexType() throws Exception {
        String combo = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/fx/db/table/DBIndexTypeComboBox.java"));
        // MySQL/MariaDB 分支保留 FULLTEXT/SPATIAL
        assertTrue(combo.contains("case MYSQL, MARIADB ->"));
        assertTrue(combo.contains("FULLTEXT"));
        assertTrue(combo.contains("SPATIAL"));
        // H2 分支保留 HASH/SPATIAL
        assertTrue(combo.contains("case H2 ->"));
        assertTrue(combo.contains("HASH"));
        // 其余方言仅 NORMAL
        assertTrue(combo.contains("default -> this.addItem(\"NORMAL\")"));
    }

    /**
     * 测试方法OptionsCoverSupportedSpecialIndexes
     *
     * @throws Exception 异常
     */
    @Test
    public void testMethodOptionsCoverSupportedSpecialIndexes() throws Exception {
        String combo = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/fx/db/table/DBIndexMethodComboBox.java"));
        // Oracle/DB2：位图、函数索引
        assertTrue(combo.contains("case ORACLE, DB2 -> List.of(\"\", \"BTREE\", \"BITMAP\", \"FUNCTION\")"));
        // 达梦：全部特殊索引方式
        String damengLine = combo.lines().filter(l -> l.contains("case DAMENG")).findFirst().orElse("");
        assertFalse("case DAMENG 分支不存在", damengLine.isEmpty());
        for (String method : List.of("HASH", "BITMAP", "CLUSTER", "FULLTEXT", "SPATIAL", "FUNCTION")) {
            assertTrue(method, damengLine.contains("\"" + method + "\""));
        }
    }
}
