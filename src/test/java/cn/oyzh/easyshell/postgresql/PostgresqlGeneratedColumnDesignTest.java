package cn.oyzh.easyshell.postgresql;

import cn.oyzh.easyshell.postgresql.generator.table.PostgresqlTableAlertSqlGenerator;
import cn.oyzh.easyshell.postgresql.generator.table.PostgresqlTableCreateSqlGenerator;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTable;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import org.junit.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;

/**
 * PostgreSQL 生成列设计与 DDL 测试。
 * <p>
 * 对齐 MySQL/MariaDB/SQLite/DB2 等方言：设计页必须能编辑普通列与生成列，
 * 且建表/改表语句要输出 {@code GENERATED ALWAYS AS (...) STORED|VIRTUAL}，不能把生成表达式当 DEFAULT。
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class PostgresqlGeneratedColumnDesignTest {

    static {
        DBColumnFieldManager.registerInitializer(DBDialect.POSTGRESQL, ShellPostgresqlColumnUtil::init);
    }

    /**
     * 建表语句输出 STORED/VIRTUAL 生成列，且不带 DEFAULT
     */
    @Test
    public void createsStoredAndVirtualGeneratedColumns() {
        PostgresqlColumn source = column("c_text", "TEXT");
        PostgresqlColumn stored = column("c_upper", "TEXT");
        stored.setGeneratedExpression("upper(\"c_text\")");
        stored.setGeneratedStorage(PostgresqlColumn.STORAGE_STORED);
        PostgresqlColumn virtual = column("c_short", "TEXT");
        virtual.setGeneratedExpression("left(\"c_text\", 3)");
        virtual.setGeneratedStorage(PostgresqlColumn.STORAGE_VIRTUAL);
        virtual.normalizeGeneratedAttributes();

        String sql = DBTableCreateSqlGenerator.generateSqlSingle(createParam(
                DBColumns.of(List.of(source, stored, virtual))), PostgresqlTableCreateSqlGenerator.class);

        assertTrue(sql, sql.contains("\"c_upper\" TEXT GENERATED ALWAYS AS (upper(\"c_text\")) STORED"));
        assertTrue(sql, sql.contains("\"c_short\" TEXT GENERATED ALWAYS AS (left(\"c_text\", 3)) VIRTUAL"));
        assertFalse(sql, sql.contains("DEFAULT upper("));
        assertFalse(sql, sql.contains("DEFAULT left("));
    }

    /**
     * 新增生成列、改用表达式、切换存储方式、退回普通列
     */
    @Test
    public void altersGeneratedColumns() {
        // 新增生成列
        PostgresqlColumn created = column("c_upper", "TEXT");
        created.setCreated(true);
        created.setGeneratedExpression("upper(\"c_text\")");
        created.setGeneratedStorage(PostgresqlColumn.STORAGE_STORED);
        String sql = DBTableAlertSqlGenerator.generateSqlSingle(alertParam(
                DBColumns.of(List.of(created))), PostgresqlTableAlertSqlGenerator.class);
        assertTrue(sql, sql.contains(" ADD COLUMN \"c_upper\" TEXT"
                + " GENERATED ALWAYS AS (upper(\"c_text\")) STORED"));
        assertFalse(sql, sql.contains("DEFAULT upper("));

        // 表达式变更：原位 SET EXPRESSION，保留索引与注释
        PostgresqlColumn expression = column("c_upper", "TEXT");
        expression.setGeneratedExpression("upper(\"c_text\")");
        expression.setGeneratedStorage(PostgresqlColumn.STORAGE_STORED);
        expression.setGeneratedExpression("lower(\"c_text\")");
        expression.setChanged(true);
        assertFalse(expression.requiresGeneratedColumnRebuild());
        sql = DBTableAlertSqlGenerator.generateSqlSingle(alertParam(
                DBColumns.of(List.of(expression))), PostgresqlTableAlertSqlGenerator.class);
        assertTrue(sql, sql.contains(" ALTER COLUMN \"c_upper\" SET EXPRESSION AS (lower(\"c_text\"))"));

        // 存储方式变更：PostgreSQL 无法原地修改，只能删除重建
        PostgresqlColumn storage = column("c_upper", "TEXT");
        storage.setGeneratedExpression("upper(\"c_text\")");
        storage.setGeneratedStorage(PostgresqlColumn.STORAGE_STORED);
        storage.setGeneratedStorage(PostgresqlColumn.STORAGE_VIRTUAL);
        storage.setChanged(true);
        assertTrue(storage.requiresGeneratedColumnRebuild());
        sql = DBTableAlertSqlGenerator.generateSqlSingle(alertParam(
                DBColumns.of(List.of(storage))), PostgresqlTableAlertSqlGenerator.class);
        assertTrue(sql, sql.contains(" DROP COLUMN \"c_upper\", ADD COLUMN \"c_upper\" TEXT"
                + " GENERATED ALWAYS AS (upper(\"c_text\")) VIRTUAL"));

        // 普通列转生成列同样只能重建
        PostgresqlColumn kind = column("c_upper", "TEXT");
        kind.setGenerated(false);
        kind.setGenerated(true);
        kind.setGeneratedExpression("upper(\"c_text\")");
        kind.normalizeGeneratedAttributes();
        kind.setChanged(true);
        assertTrue(kind.requiresGeneratedColumnRebuild());
        sql = DBTableAlertSqlGenerator.generateSqlSingle(alertParam(
                DBColumns.of(List.of(kind))), PostgresqlTableAlertSqlGenerator.class);
        assertTrue(sql, sql.contains(" DROP COLUMN \"c_upper\", ADD COLUMN \"c_upper\" TEXT"
                + " GENERATED ALWAYS AS (upper(\"c_text\")) STORED"));
    }

    /**
     * 生成列与普通列互斥属性互斥清理
     */
    @Test
    public void normalizesGeneratedAttributes() {
        PostgresqlColumn generated = column("c_upper", "TEXT");
        generated.setDefaultValue("'x'");
        generated.setAutoIncrement(true);
        generated.setUpdateOnCurrentTimestamp(true);
        generated.setGeneratedExpression("upper(\"c_text\")");
        generated.normalizeGeneratedAttributes();

        assertTrue(generated.isGenerated());
        assertEquals(PostgresqlColumn.STORAGE_STORED, generated.getGeneratedStorage());
        assertFalse(generated.isAutoIncrement());
        assertFalse(generated.isUpdateOnCurrentTimestamp());
        assertNull(generated.getDefaultValue());
        assertFalse(generated.isVirtual());

        generated.setGeneratedStorage(PostgresqlColumn.STORAGE_VIRTUAL);
        generated.normalizeGeneratedAttributes();
        assertTrue(generated.isVirtual());

        generated.setGenerated(false);
        generated.normalizeGeneratedAttributes();
        assertNull(generated.getGeneratedExpression());
        assertNull(generated.getGeneratedStorage());
        assertFalse(generated.isVirtual());
    }

    /**
     * 生成列表达式为空时视为无效（保存前的校验必须能指到具体列）
     */
    @Test
    public void generatedColumnWithoutExpressionIsInvalid() {
        PostgresqlColumn column = column("c_upper", "TEXT");
        column.setGenerated(true);
        assertTrue(column.isInvalid());

        column.setGeneratedExpression("upper(\"c_text\")");
        assertFalse(column.isInvalid());
    }

    /**
     * 设计页额外面板必须提供生成列控件，且文案齐全
     *
     * @throws Exception 异常
     */
    @Test
    public void designUiContainsGeneratedColumnControls() throws Exception {
        String fxml = Files.readString(Path.of(
                "src/main/resources/tabs/postgresql/table/shellPostgresqlTableColumnExtra.fxml"));
        String controller = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/tabs/postgresql/table/ShellPostgresqlTableColumnExtraController.java"));

        assertTrue(fxml.contains("fx:id=\"columnKind\""));
        assertTrue(fxml.contains("fx:id=\"generatedExpression\""));
        assertTrue(fxml.contains("fx:id=\"generatedStorage\""));
        assertTrue(controller.contains("normalizeGeneratedAttributes()"));
        assertTrue(controller.contains("setGeneratedExpression("));
        assertTrue(controller.contains("setGeneratedStorage("));

        for (String locale : List.of("zh_CN", "zh_TW", "en", "ja_JP", "ko_KR", "de", "fr_FR", "it_IT")) {
            Properties properties = new Properties();
            try (InputStream stream = getClass().getClassLoader()
                    .getResourceAsStream("i18n_" + locale + ".properties")) {
                assertTrue("missing resource for " + locale, stream != null);
                properties.load(stream);
            }
            assertTrue(locale, properties.containsKey("shell.postgresql.column.kind"));
            assertTrue(locale, properties.containsKey("shell.postgresql.expression"));
            assertTrue(locale, properties.containsKey("shell.postgresql.generatedStorage"));
        }
    }

    /**
     * 获取表
     *
     * @return 处理结果
     */
    private static PostgresqlTable table() {
        PostgresqlTable table = new PostgresqlTable();
        table.setSchema("demo");
        table.setName("dt_generated");
        return table;
    }

    /**
     * 获取建表参数
     *
     * @param columns 字段
     * @return 处理结果
     */
    private static DBTableCreateParam<PostgresqlTable> createParam(DBColumns<PostgresqlColumn> columns) {
        PostgresqlTable table = table();
        DBTableCreateParam<PostgresqlTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(columns);
        return param;
    }

    /**
     * 获取改表参数
     *
     * @param columns 字段
     * @return 处理结果
     */
    private static DBTableAlertParam<PostgresqlTable> alertParam(DBColumns<PostgresqlColumn> columns) {
        PostgresqlTable table = table();
        DBTableAlertParam<PostgresqlTable> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setColumns(columns);
        return param;
    }

    /**
     * 获取列
     *
     * @param name 名称
     * @param type 类型
     * @return 处理结果
     */
    private static PostgresqlColumn column(String name, String type) {
        PostgresqlColumn column = new PostgresqlColumn();
        column.setName(name);
        column.setType(type);
        column.setSchema("demo");
        column.setTableName("dt_generated");
        column.setNullable(true);
        return column;
    }
}
