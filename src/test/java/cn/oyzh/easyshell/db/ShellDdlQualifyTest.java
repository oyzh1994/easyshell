package cn.oyzh.easyshell.db;

import cn.oyzh.fx.db.DBDialect;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 语句模式限定测试。
 * <p>
 * SQL Server 的 JDBC 连接无法通过 {@code setSchema} 切换会话默认模式，未限定的 DDL/DML
 * 会落到登录默认模式（通常是 dbo）。模式既然由调用方显式提供，就在语句层补全限定名，
 * 本测试固定这套规则与全部豁免场景。
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class ShellDdlQualifyTest {

    /**
     * 目标模式
     */
    private static final String SCHEMA = "EASYSHELL_SRC";

    /**
     * 建表语句补全模式
     */
    @Test
    public void createTableGetsSchema() {
        assertEquals("CREATE TABLE [EASYSHELL_SRC].[t] ([id] int)",
                ShellDdlHelper.qualifySchema("CREATE TABLE t ([id] int)", SCHEMA, DBDialect.SQLSERVER));
    }

    /**
     * 建视图、序列、过程的语句补全模式
     */
    @Test
    public void otherCreateObjectsGetSchema() {
        assertEquals("CREATE VIEW [EASYSHELL_SRC].[v] AS SELECT 1 AS a",
                ShellDdlHelper.qualifySchema("CREATE VIEW v AS SELECT 1 AS a", SCHEMA, DBDialect.SQLSERVER));
        assertEquals("CREATE SEQUENCE [EASYSHELL_SRC].[seq] START WITH 1",
                ShellDdlHelper.qualifySchema("CREATE SEQUENCE seq START WITH 1", SCHEMA, DBDialect.SQLSERVER));
        assertEquals("CREATE PROCEDURE [EASYSHELL_SRC].[p] AS SELECT 1",
                ShellDdlHelper.qualifySchema("CREATE PROCEDURE p AS SELECT 1", SCHEMA, DBDialect.SQLSERVER));
        assertEquals("CREATE OR ALTER VIEW [EASYSHELL_SRC].[v] AS SELECT 1 AS a",
                ShellDdlHelper.qualifySchema("CREATE OR ALTER VIEW v AS SELECT 1 AS a", SCHEMA, DBDialect.SQLSERVER));
    }

    /**
     * 改对象语句补全模式
     */
    @Test
    public void alterObjectGetsSchema() {
        assertEquals("ALTER TABLE [EASYSHELL_SRC].[t] ADD [c] int",
                ShellDdlHelper.qualifySchema("ALTER TABLE t ADD [c] int", SCHEMA, DBDialect.SQLSERVER));
        assertEquals("ALTER SEQUENCE [EASYSHELL_SRC].[seq] RESTART WITH 10",
                ShellDdlHelper.qualifySchema("ALTER SEQUENCE seq RESTART WITH 10", SCHEMA, DBDialect.SQLSERVER));
    }

    /**
     * 删对象语句（含 IF EXISTS）补全模式
     */
    @Test
    public void dropObjectGetsSchema() {
        assertEquals("DROP TABLE IF EXISTS [EASYSHELL_SRC].[t]",
                ShellDdlHelper.qualifySchema("DROP TABLE IF EXISTS t", SCHEMA, DBDialect.SQLSERVER));
        assertEquals("DROP PROCEDURE IF EXISTS [EASYSHELL_SRC].[p]",
                ShellDdlHelper.qualifySchema("DROP PROCEDURE IF EXISTS p", SCHEMA, DBDialect.SQLSERVER));
        assertEquals("DROP TYPE BODY [EASYSHELL_SRC].[t]",
                ShellDdlHelper.qualifySchema("DROP TYPE BODY t", SCHEMA, DBDialect.SQLSERVER));
    }

    /**
     * 类型语句（含 BODY、OR REPLACE、包裹符）补全模式
     */
    @Test
    public void typeStatementsGetSchema() {
        assertEquals("CREATE TYPE [EASYSHELL_SRC].[ssn] FROM varchar(11) NOT NULL",
                ShellDdlHelper.qualifySchema("CREATE TYPE ssn FROM varchar(11) NOT NULL", SCHEMA, DBDialect.SQLSERVER));
        assertEquals("CREATE TYPE [EASYSHELL_SRC].[phone_list] AS TABLE ([phone] varchar(20))",
                ShellDdlHelper.qualifySchema("CREATE TYPE phone_list AS TABLE ([phone] varchar(20))",
                        SCHEMA, DBDialect.SQLSERVER));
        assertEquals("CREATE OR REPLACE TYPE BODY [EASYSHELL_SRC].[t] AS BEGIN NULL; END;",
                ShellDdlHelper.qualifySchema("CREATE OR REPLACE TYPE BODY t AS BEGIN NULL; END;",
                        SCHEMA, DBDialect.SQLSERVER));
        assertEquals("CREATE TYPE [EASYSHELL_SRC].[ssn] FROM varchar(11)",
                ShellDdlHelper.qualifySchema("CREATE TYPE [ssn] FROM varchar(11)", SCHEMA, DBDialect.SQLSERVER));
    }

    /**
     * 已带模式限定的语句保持不变
     */
    @Test
    public void qualifiedStatementsKeepSchema() {
        for (String sql : List.of(
                "CREATE TABLE [dbo].[t] ([id] int)",
                "CREATE TABLE dbo.t ([id] int)",
                "CREATE TABLE \"other\".\"t\" ([id] int)",
                "DROP TABLE IF EXISTS [dbo].[t]",
                "INSERT INTO dbo.t ([id]) VALUES (1)")) {
            assertEquals(sql, ShellDdlHelper.qualifySchema(sql, SCHEMA, DBDialect.SQLSERVER));
        }
    }

    /**
     * 非模式对象语句保持不变
     */
    @Test
    public void schemaLevelStatementsAreIgnored() {
        for (String sql : List.of(
                "CREATE DATABASE demo",
                "DROP DATABASE demo",
                "ALTER DATABASE demo SET RECOVERY SIMPLE",
                "CREATE SCHEMA demo",
                "DROP SCHEMA demo",
                "CREATE USER demo FOR LOGIN demo",
                "GRANT SELECT ON demo TO demo",
                "EXEC sp_rename 'a', 'b'")) {
            assertEquals(sql, ShellDdlHelper.qualifySchema(sql, SCHEMA, DBDialect.SQLSERVER));
        }
    }

    /**
     * 索引不补模式（归属由 ON 的表决定）
     */
    @Test
    public void indexStatementsKeepNames() {
        for (String sql : List.of(
                "CREATE INDEX [idx] ON [EASYSHELL_SRC].[t] ([c])",
                "CREATE UNIQUE CLUSTERED INDEX idx2 ON [EASYSHELL_SRC].[t] ([c])",
                "DROP INDEX [idx] ON [EASYSHELL_SRC].[t]")) {
            assertEquals(sql, ShellDdlHelper.qualifySchema(sql, SCHEMA, DBDialect.SQLSERVER));
        }
    }

    /**
     * 临时表与表变量不补模式
     */
    @Test
    public void temporaryObjectsAreIgnored() {
        for (String sql : List.of(
                "CREATE TABLE #tmp ([id] int)",
                "CREATE TABLE ##global_tmp ([id] int)",
                "INSERT INTO #tmp ([id]) VALUES (1)",
                "DELETE FROM @tableVar")) {
            assertEquals(sql, ShellDdlHelper.qualifySchema(sql, SCHEMA, DBDialect.SQLSERVER));
        }
    }

    /**
     * DML 写目标表补全模式
     */
    @Test
    public void dmlTargetGetsSchema() {
        assertEquals("INSERT INTO [EASYSHELL_SRC].[t] ([id]) VALUES (1)",
                ShellDdlHelper.qualifySchema("INSERT INTO t ([id]) VALUES (1)", SCHEMA, DBDialect.SQLSERVER));
        assertEquals("UPDATE [EASYSHELL_SRC].[t] SET [c] = 1",
                ShellDdlHelper.qualifySchema("UPDATE t SET [c] = 1", SCHEMA, DBDialect.SQLSERVER));
        assertEquals("DELETE FROM [EASYSHELL_SRC].[t] WHERE [id] = 1",
                ShellDdlHelper.qualifySchema("DELETE FROM t WHERE [id] = 1", SCHEMA, DBDialect.SQLSERVER));
        assertEquals("TRUNCATE TABLE [EASYSHELL_SRC].[t]",
                ShellDdlHelper.qualifySchema("TRUNCATE TABLE t", SCHEMA, DBDialect.SQLSERVER));
        assertEquals("MERGE [EASYSHELL_SRC].[t] AS tgt USING src ON 1 = 1",
                ShellDdlHelper.qualifySchema("MERGE t AS tgt USING src ON 1 = 1", SCHEMA, DBDialect.SQLSERVER));
    }

    /**
     * 通用表表达式、函数目标、统计信息语句不补模式
     */
    @Test
    public void riskyDmlFormsAreIgnored() {
        for (String sql : List.of(
                // CTE 名不是表，补模式会破坏语句
                "WITH cte AS (SELECT 1 AS a) DELETE FROM cte",
                "UPDATE STATISTICS t",
                "INSERT INTO OPENROWSET('SQLNCLI', 'x', 'SELECT 1') SELECT 1")) {
            assertEquals(sql, ShellDdlHelper.qualifySchema(sql, SCHEMA, DBDialect.SQLSERVER));
        }
    }

    /**
     * 查询语句不做改写（SELECT 的表引用需语法树，另行处理）
     */
    @Test
    public void selectStatementsAreUntouched() {
        for (String sql : List.of(
                "SELECT * FROM t",
                "SELECT * FROM dbo.t a JOIN other.t b ON a.id = b.id")) {
            assertEquals(sql, ShellDdlHelper.qualifySchema(sql, SCHEMA, DBDialect.SQLSERVER));
        }
    }

    /**
     * 批量补全与空模式回退
     */
    @Test
    public void listQualifyAndBlankSchemaFallback() {
        List<String> qualified = ShellDdlHelper.qualifySchema(
                Arrays.asList("CREATE TABLE t ([id] int)", "DROP TABLE t"), SCHEMA, DBDialect.SQLSERVER);
        assertEquals(Arrays.asList("CREATE TABLE [EASYSHELL_SRC].[t] ([id] int)",
                "DROP TABLE [EASYSHELL_SRC].[t]"), qualified);
        List<String> origin = Arrays.asList("CREATE TABLE t ([id] int)");
        assertEquals(origin, ShellDdlHelper.qualifySchema(origin, "  ", DBDialect.SQLSERVER));
        assertEquals(origin, ShellDdlHelper.qualifySchema(origin, null, DBDialect.SQLSERVER));
    }

    /**
     * CTE 判定
     */
    @Test
    public void cteDetection() {
        assertTrue(ShellDdlHelper.isCteSql("with x as (select 1) select * from x"));
        assertFalse(ShellDdlHelper.isCteSql("SELECT * FROM t"));
    }

    /**
     * DDL 判定：建表等语句需要刷新补全索引，查询与注释不能误判
     */
    @Test
    public void ddlDetection() {
        assertTrue(ShellDdlHelper.isDdl("CREATE TABLE demo.complex_types (id int)"));
        assertTrue(ShellDdlHelper.isDdl("  -- create table\n  alter table t add c int;"));
        assertTrue(ShellDdlHelper.isDdl("/* x */ DROP VIEW v; SELECT 1"));
        assertFalse(ShellDdlHelper.isDdl("SELECT * FROM t"));
        assertFalse(ShellDdlHelper.isDdl("-- CREATE TABLE t (id int)\nSELECT 1"));
        assertFalse(ShellDdlHelper.isDdl(" "));
    }
}
