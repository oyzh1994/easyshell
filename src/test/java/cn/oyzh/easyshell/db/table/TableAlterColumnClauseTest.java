package cn.oyzh.easyshell.db.table;

import cn.oyzh.easyshell.dameng.generator.table.DamengTableAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.object.DamengColumn;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.db2.generator.table.Db2TableAlertSqlGenerator;
import cn.oyzh.easyshell.db2.object.Db2Column;
import cn.oyzh.easyshell.db2.object.Db2Table;
import cn.oyzh.easyshell.h2.generator.table.H2TableAlertSqlGenerator;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.h2.object.H2Table;
import cn.oyzh.easyshell.mariadb.generator.table.MariadbTableAlertSqlGenerator;
import cn.oyzh.easyshell.mariadb.object.MariadbColumn;
import cn.oyzh.easyshell.mariadb.object.MariadbTable;
import cn.oyzh.easyshell.mysql.generator.table.MysqlTableAlertSqlGenerator;
import cn.oyzh.easyshell.mysql.object.MysqlColumn;
import cn.oyzh.easyshell.mysql.object.MysqlTable;
import cn.oyzh.easyshell.oracle.generator.table.OracleTableAlertSqlGenerator;
import cn.oyzh.easyshell.oracle.object.OracleColumn;
import cn.oyzh.easyshell.oracle.object.OracleTable;
import cn.oyzh.easyshell.postgresql.generator.table.PostgresqlTableAlertSqlGenerator;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTable;
import cn.oyzh.easyshell.sqlite.generator.table.SQLiteTableAlertSqlGenerator;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.easyshell.sqlserver.generator.table.SqlServerTableAlertSqlGenerator;
import cn.oyzh.easyshell.sqlserver.object.SqlServerColumn;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTable;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.easyshell.util.mysql.ShellMysqlColumnUtil;
import cn.oyzh.easyshell.util.oracle.ShellOracleColumnUtil;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.table.DBTable;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;

/**
 * ALTER TABLE 字段子句拼接回归测试。
 *
 * <p>用户反馈达梦保存两列重命名时生成
 * {@code RENAME COLUMN a TO a2, RENAME COLUMN b TO b2} 单条语句，
 * 达梦报 [-2007] 语法错误：一条 ALTER TABLE 只接受一个 RENAME COLUMN 子句。
 * 真机探测确认达梦的 RENAME COLUMN / DROP COLUMN 都不支持多列逗号拼接，
 * 而 ADD COLUMN (...) / MODIFY (...) 支持多列括号写法。本测试覆盖
 * 「多列重命名」「多列删除」「混合变更」三类场景，确保达梦逐列生成独立语句，
 * 同时校验其他方言各自的分句方式不被破坏。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class TableAlterColumnClauseTest {

    @BeforeClass
    public static void initFields() {
        DBColumnFieldManager.registerInitializer(DBDialect.DAMENG, ShellDamengColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.ORACLE, ShellOracleColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.POSTGRESQL, ShellPostgresqlColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.DB2, ShellDb2ColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.SQLSERVER, ShellSqlServerColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.MYSQL, ShellMysqlColumnUtil::init);
    }

    /**
     * 达梦：两列重命名为两条独立语句，不再逗号拼接
     */
    @Test
    public void damengMultipleRenamesAreSeparateStatements() {
        DamengTable table = damengTable();
        DBTableAlertParam<DamengTable> param = new DBTableAlertParam<>(table);
        param.setColumns(DBColumns.of(List.of(
                renamedDamengColumn("name2", "name22"),
                renamedDamengColumn("age1", "age12"))));

        List<String> sqlList = DBTableAlertSqlGenerator.generateSql(param, DamengTableAlertSqlGenerator.class);
        String sql = String.join("\n", sqlList);

        assertEquals("两列重命名应生成两条语句，实际:\n" + sql, 2, count(sql, "RENAME COLUMN"));
        assertFalse("RENAME COLUMN 不应与逗号拼接，实际:\n" + sql, sql.contains("TO \"name22\","));
        assertFalse("RENAME COLUMN 不应与逗号拼接，实际:\n" + sql, sql.contains(",\n RENAME COLUMN"));
        assertTrue(sql, sql.contains("RENAME COLUMN \"name2\" TO \"name22\";"));
        assertTrue(sql, sql.contains("RENAME COLUMN \"age1\" TO \"age12\";"));
        for (String statement : sqlList) {
            assertTrue("每条语句最多一个 RENAME COLUMN，实际:\n" + statement,
                    count(statement, "RENAME COLUMN") <= 1);
        }
    }

    /**
     * 达梦：多列删除为多条独立语句
     */
    @Test
    public void damengMultipleDropsAreSeparateStatements() {
        DamengTable table = damengTable();
        DBTableAlertParam<DamengTable> param = new DBTableAlertParam<>(table);
        param.setColumns(DBColumns.of(List.of(
                deletedDamengColumn("c1"), deletedDamengColumn("c2"), deletedDamengColumn("c3"))));

        List<String> sqlList = DBTableAlertSqlGenerator.generateSql(param, DamengTableAlertSqlGenerator.class);
        String sql = String.join("\n", sqlList);

        assertEquals("三列删除应生成三条语句，实际:\n" + sql, 3, count(sql, "DROP COLUMN"));
        assertFalse("DROP COLUMN 不应与逗号拼接，实际:\n" + sql, sql.contains(",\n DROP COLUMN"));
        for (String statement : sqlList) {
            assertTrue("每条语句最多一个 DROP COLUMN，实际:\n" + statement,
                    count(statement, "DROP COLUMN") <= 1);
        }
    }

    /**
     * 达梦：重命名 + 删除 + 新增 + 修改混合，重命名/删除仍逐条，ADD 允许多列括号
     */
    @Test
    public void damengMixedChangesSplitRenameAndDropButBatchAdd() {
        DamengTable table = damengTable();
        DBTableAlertParam<DamengTable> param = new DBTableAlertParam<>(table);
        List<DBColumn> columns = new ArrayList<>();
        columns.add(renamedDamengColumn("name2", "name22"));
        columns.add(renamedDamengColumn("age1", "age12"));
        columns.add(deletedDamengColumn("old_col"));
        columns.add(createdDamengColumn("new1"));
        columns.add(createdDamengColumn("new2"));
        columns.add(modifiedDamengColumn("status"));
        param.setColumns(DBColumns.of(columns));

        List<String> sqlList = DBTableAlertSqlGenerator.generateSql(param, DamengTableAlertSqlGenerator.class);
        String sql = String.join("\n", sqlList);

        assertEquals("重命名必须逐列，实际:\n" + sql, 2, count(sql, "RENAME COLUMN"));
        assertEquals("删除必须逐列，实际:\n" + sql, 1, count(sql, "DROP COLUMN"));
        assertFalse("RENAME COLUMN 不应与逗号拼接，实际:\n" + sql, sql.contains("TO \"name22\","));
        assertFalse("RENAME COLUMN 不应与逗号拼接，实际:\n" + sql, sql.contains(",\n RENAME COLUMN"));
        assertFalse("DROP COLUMN 不应与逗号拼接，实际:\n" + sql, sql.contains(",\n DROP COLUMN"));
        // 达梦支持 ADD COLUMN (c1 ..., c2 ...) 的多列括号写法
        assertTrue("新增列应按括号批量，实际:\n" + sql, sql.contains("ADD COLUMN ("));
        for (String statement : sqlList) {
            assertTrue("RENAME/DROP 语句不应含逗号拼接，实际:\n" + statement,
                    !statement.contains("RENAME COLUMN") || count(statement, "RENAME COLUMN") == 1);
        }
    }

    /**
     * 其他方言：重命名仍是每列一条语句（不被达梦修复影响）
     */
    @Test
    public void otherDialectsKeepTheirRenameStyle() {
        // Oracle / DB2 / PostgreSQL：每列一条 RENAME COLUMN
        assertOneRenamePerStatement("Oracle", DBTableAlertSqlGenerator.generateSql(
                alertParam(new OracleTable(), List.of(renamed("OracleColumn", "c1", "c11"), renamed("OracleColumn", "c2", "c22"))), OracleTableAlertSqlGenerator.class),
                "RENAME COLUMN");
        assertOneRenamePerStatement("DB2", DBTableAlertSqlGenerator.generateSql(
                alertParam(new Db2Table(), List.of(renamed("Db2Column", "c1", "c11"), renamed("Db2Column", "c2", "c22"))), Db2TableAlertSqlGenerator.class),
                "RENAME COLUMN");
        assertOneRenamePerStatement("PG", DBTableAlertSqlGenerator.generateSql(
                alertParam(new PostgresqlTable(), List.of(renamed("PostgresqlColumn", "c1", "c11"), renamed("PostgresqlColumn", "c2", "c22"))), PostgresqlTableAlertSqlGenerator.class),
                "RENAME COLUMN");
        // SQL Server：每列一条 sp_rename
        List<String> ssSql = DBTableAlertSqlGenerator.generateSql(
                alertParam(new SqlServerTable(), List.of(
                        renamed("SqlServerColumn", "c1", "c11"), renamed("SqlServerColumn", "c2", "c22"))), SqlServerTableAlertSqlGenerator.class);
        assertEquals("SQL Server 重命名应逐列 sp_rename，实际:\n" + String.join("\n", ssSql),
                2, count(String.join("\n", ssSql), "sp_rename"));
        // MySQL：合并到单条 ALTER，使用 CHANGE COLUMN（非 RENAME COLUMN）
        List<String> mySql = DBTableAlertSqlGenerator.generateSql(
                alertParam(new MysqlTable(), List.of(
                        renamed("MysqlColumn", "c1", "c11"), renamed("MysqlColumn", "c2", "c22"))), MysqlTableAlertSqlGenerator.class);
        String myText = String.join("\n", mySql);
        assertTrue(myText, myText.contains("CHANGE COLUMN"));
        assertFalse("MySQL 不应生成 RENAME COLUMN，实际:\n" + myText, myText.contains("RENAME COLUMN"));
    }

    /**
     * 同一次保存里把列改名后立即删除：删列必须按库中仍存在的原名执行。
     *
     * <p>用户实测 Oracle：t1_id → t1_id1（未保存）再删除，生成
     * {@code DROP COLUMN "t1_id1"}，库里仍是 t1_id，报 ORA-00904。
     * 未保存的改名不应进入任何 DDL；H2/SQLite 重建表时本就不引用被删列，
     * 只要求新名不泄漏。</p>
     */
    @Test
    public void renameThenDropColumnUsesOriginalName() {
        // 逐列 DROP 的方言：DROP COLUMN 必须指向库中原名
        assertRenameThenDrop("Oracle", new OracleTable(), "OracleColumn", "t1",
                param -> {
                    param.setIdentitySupported(true);
                    return DBTableAlertSqlGenerator.generateSql(param, OracleTableAlertSqlGenerator.class);
                }, true);
        assertRenameThenDrop("Dameng", new DamengTable(), "DamengColumn", "t1",
                param -> DBTableAlertSqlGenerator.generateSql(param, DamengTableAlertSqlGenerator.class), true);
        assertRenameThenDrop("DB2", new Db2Table(), "Db2Column", "t1",
                param -> DBTableAlertSqlGenerator.generateSql(param, Db2TableAlertSqlGenerator.class), true);
        assertRenameThenDrop("PostgreSQL", new PostgresqlTable(), "PostgresqlColumn", "t1",
                param -> DBTableAlertSqlGenerator.generateSql(param, PostgresqlTableAlertSqlGenerator.class), true);
        assertRenameThenDrop("SQLServer", new SqlServerTable(), "SqlServerColumn", "t1",
                param -> DBTableAlertSqlGenerator.generateSql(param, SqlServerTableAlertSqlGenerator.class), true);
        // MySQL/MariaDB 把 DROP 合并在一条 ALTER 中，同样必须按原名
        assertRenameThenDrop("MySQL", new MysqlTable(), "MysqlColumn", "t1",
                param -> DBTableAlertSqlGenerator.generateSql(param, MysqlTableAlertSqlGenerator.class), true);
        assertRenameThenDrop("MariaDB", new MariadbTable(), "MariadbColumn", "t1",
                param -> DBTableAlertSqlGenerator.generateSql(param, MariadbTableAlertSqlGenerator.class), true);
        // 重建表方言：被删列完全不进入新表定义，新名也不得出现在复制语句里
        assertRenameThenDrop("H2", new H2Table(), "H2Column", "t1",
                param -> DBTableAlertSqlGenerator.generateSql(param, H2TableAlertSqlGenerator.class), false);
        assertRenameThenDrop("SQLite", new SQLiteTable(), "SQLiteColumn", "t1",
                param -> DBTableAlertSqlGenerator.generateSql(param, SQLiteTableAlertSqlGenerator.class), false);
    }

    /**
     * 构造「已改名 + 已删除」列并执行断言。
     */
    /**
     * 达梦：改名 + 生成列重建时，DROP 必须发生在 rename 之后并按新名删除。
     *
     * <p>生成列重建走「RENAME COLUMN 旧→新 → DROP COLUMN →  ADD COLUMN 新」，
     * 若 DROP 用 originalName，则 rename 后库中原名已不存在，报「无效列名」。
     * 与 Oracle 的顺序保持一致。</p>
     */
    @Test
    public void damengGeneratedRebuildWithRenameDropsNewName() {
        DamengTable table = damengTable();
        DamengColumn column = new DamengColumn("c1");
        column.setType("VARCHAR");
        column.setSize(32);
        column.initStatus();
        column.setName("c1_new");
        column.setGenerated(true);
        column.setGeneratedExpression("1+1");
        column.setChanged(true);
        DBTableAlertParam<DamengTable> param = new DBTableAlertParam<>(table);
        param.setColumns(DBColumns.of(List.of(column)));

        List<String> sqlList = DBTableAlertSqlGenerator.generateSql(param, DamengTableAlertSqlGenerator.class);
        String sql = String.join("\n", sqlList);

        assertTrue(sql, sql.contains("RENAME COLUMN \"c1\" TO \"c1_new\";"));
        assertTrue("rename 后应按新名删除生成列，实际:\n" + sql,
                sql.contains("DROP COLUMN \"c1_new\";"));
        assertFalse("rename 后原列已不存在，不得按原名删除，实际:\n" + sql,
                sql.contains("DROP COLUMN \"c1\";"));
        assertTrue(sql, sql.contains("c1_new\" VARCHAR(32) GENERATED ALWAYS AS (1+1)"));
    }

    private static void assertRenameThenDrop(String dialect, DBTable table, String columnSimpleName,
                                             String tableName,
                                             java.util.function.Function<DBTableAlertParam<?>, List<String>> generator,
                                             boolean expectOriginalName) {
        table.setSchema("DEMO");
        table.setName(tableName);
        DBColumn retained = newColumn(columnSimpleName, "id");
        retained.setType("INTEGER");
        retained.initStatus();
        DBColumn renamedThenDeleted = newColumn(columnSimpleName, "t1_id");
        renamedThenDeleted.setType("INTEGER");
        renamedThenDeleted.initStatus();
        renamedThenDeleted.setName("t1_id1");
        renamedThenDeleted.setDeleted(true);
        DBTableAlertParam<?> param = new DBTableAlertParam<>(table);
        param.setColumns(DBColumns.of(List.of(retained, renamedThenDeleted)));
        String sql = String.join("\n", generator.apply(param));
        assertFalse(dialect + " 未保存的新列名不得进入删列 DDL，实际:\n" + sql,
                sql.contains("t1_id1"));
        if (expectOriginalName) {
            assertTrue(dialect + " 应按库中原名删除列，实际:\n" + sql,
                    sql.contains("t1_id"));
        }
    }

    private static void assertOneRenamePerStatement(String dialect, List<String> sqlList, String token) {
        String text = String.join("\n", sqlList);
        assertTrue(dialect + " 应生成重命名语句，实际:\n" + text, text.contains(token));
        for (String statement : sqlList) {
            assertTrue(dialect + " 每条语句最多一个 " + token + "，实际:\n" + statement,
                    count(statement, token) <= 1);
        }
    }

    private static int count(String text, String token) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        int count = 0;
        int from = 0;
        while ((from = text.indexOf(token, from)) >= 0) {
            count++;
            from += token.length();
        }
        return count;
    }

    private static DamengTable damengTable() {
        DamengTable table = new DamengTable();
        table.setSchema("DEMO");
        table.setName("t1");
        return table;
    }

    private static <T extends DBTable> DBTableAlertParam<T> alertParam(T table, List<DBColumn> columns) {
        DBTableAlertParam<T> param = new DBTableAlertParam<>(table);
        param.setColumns(DBColumns.of(columns));
        return param;
    }

    /**
     * 通过类名反射构造方言列，避免为每个方言写重复工厂方法。
     */
    private static DBColumn renamed(String columnSimpleName, String original, String target) {
        DBColumn column = newColumn(columnSimpleName, original);
        column.initStatus();
        column.setName(target);
        column.setChanged(true);
        return column;
    }

    private static DBColumn newColumn(String simpleName, String name) {
        return switch (simpleName) {
            case "OracleColumn" -> new OracleColumn(name);
            case "DamengColumn" -> new DamengColumn(name);
            case "Db2Column" -> new Db2Column(name);
            case "PostgresqlColumn" -> new PostgresqlColumn(name);
            case "SqlServerColumn" -> new SqlServerColumn(name);
            case "MysqlColumn" -> new MysqlColumn(name);
            case "MariadbColumn" -> new MariadbColumn(name);
            case "H2Column" -> new H2Column(name);
            case "SQLiteColumn" -> new SQLiteColumn(name);
            default -> throw new IllegalArgumentException(simpleName);
        };
    }

    private static DamengColumn renamedDamengColumn(String original, String target) {
        DamengColumn column = baseDamengColumn(original);
        column.initStatus();
        column.setName(target);
        column.setChanged(true);
        return column;
    }

    private static DamengColumn deletedDamengColumn(String name) {
        DamengColumn column = baseDamengColumn(name);
        column.setDeleted(true);
        return column;
    }

    private static DamengColumn createdDamengColumn(String name) {
        DamengColumn column = baseDamengColumn(name);
        column.setCreated(true);
        return column;
    }

    private static DamengColumn modifiedDamengColumn(String name) {
        DamengColumn column = baseDamengColumn(name);
        column.initStatus();
        column.setType("VARCHAR2(64)");
        column.setChanged(true);
        return column;
    }

    private static DamengColumn baseDamengColumn(String name) {
        DamengColumn column = new DamengColumn(name);
        column.setType("VARCHAR");
        column.setSize(32);
        column.setNullable(true);
        column.setSchema("DEMO");
        column.setTableName("t1");
        return column;
    }
}
