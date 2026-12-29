package cn.oyzh.easyshell.jdbc;

import cn.oyzh.easyshell.util.jdbc.ShellJdbcRoutineDdlUtil;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcRoutineDdlUtil.RoutineParam;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 通用 JDBC 例程 DDL 合成工具测试。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class JdbcRoutineDdlUtilTest {

    /**
     * 产品分类：MySQL 系与 PostgreSQL 系识别。
     */
    @Test
    public void productClassification() {
        assertTrue(ShellJdbcRoutineDdlUtil.isMysqlLikeProduct("mysql"));
        assertTrue(ShellJdbcRoutineDdlUtil.isMysqlLikeProduct("mariadb"));
        assertTrue(ShellJdbcRoutineDdlUtil.isMysqlLikeProduct("tidb"));
        assertTrue(ShellJdbcRoutineDdlUtil.isMysqlLikeProduct("dolt"));
        assertFalse(ShellJdbcRoutineDdlUtil.isMysqlLikeProduct("postgresql"));

        assertTrue(ShellJdbcRoutineDdlUtil.isPostgresLikeProduct("postgresql"));
        assertTrue(ShellJdbcRoutineDdlUtil.isPostgresLikeProduct("kingbasees"));
        assertTrue(ShellJdbcRoutineDdlUtil.isPostgresLikeProduct("opengauss"));
        assertFalse(ShellJdbcRoutineDdlUtil.isPostgresLikeProduct("mysql"));
        assertFalse(ShellJdbcRoutineDdlUtil.isPostgresLikeProduct(null));
    }

    /**
     * MySQL 系：函数带返回类型与特征，过程无返回类型。
     */
    @Test
    public void mysqlSynthesis() {
        String functionDdl = ShellJdbcRoutineDdlUtil.buildDdl("mysql", "`demo`.`fn_p`", "FUNCTION",
                List.of(new RoutineParam("IN", "a", "int"), new RoutineParam("IN", "b", "varchar(10)")),
                "int", "RETURN a + LENGTH(b)", null, "YES", "CONTAINS SQL", "DEFINER");
        assertTrue(functionDdl, functionDdl.startsWith("CREATE FUNCTION `demo`.`fn_p`(IN a int, IN b varchar(10)) RETURNS int"));
        assertTrue(functionDdl, functionDdl.contains("DETERMINISTIC"));
        assertTrue(functionDdl, functionDdl.contains("CONTAINS SQL"));
        assertTrue(functionDdl, functionDdl.contains("SQL SECURITY DEFINER"));
        assertTrue(functionDdl, functionDdl.contains("RETURN a + LENGTH(b)"));

        String procedureDdl = ShellJdbcRoutineDdlUtil.buildDdl("mysql", "`demo`.`sp_p`", "PROCEDURE",
                List.of(new RoutineParam("IN", "x", "int"), new RoutineParam("OUT", "y", "int")),
                null, "SET y = x + 1", null, "NO", "MODIFIES SQL DATA", "INVOKER");
        assertTrue(procedureDdl, procedureDdl.startsWith("CREATE PROCEDURE `demo`.`sp_p`(IN x int, OUT y int)"));
        assertFalse(procedureDdl, procedureDdl.contains("RETURNS"));
        assertTrue(procedureDdl, procedureDdl.contains("NOT DETERMINISTIC"));
        assertTrue(procedureDdl, procedureDdl.contains("SQL SECURITY INVOKER"));
        assertTrue(procedureDdl, procedureDdl.contains("SET y = x + 1"));
    }

    /**
     * PostgreSQL 系：函数带 RETURNS 与语言，过程无 RETURNS；函数体含美元引号时换标签。
     */
    @Test
    public void postgresSynthesis() {
        String functionDdl = ShellJdbcRoutineDdlUtil.buildDdl("postgresql", "\"public\".\"fn_p\"", "FUNCTION",
                List.of(new RoutineParam("IN", "a", "integer")),
                "numeric", "SELECT a + 1", "sql", "NO", "MODIFIES", "INVOKER");
        assertTrue(functionDdl, functionDdl.startsWith("CREATE OR REPLACE FUNCTION \"public\".\"fn_p\"(IN a integer)"));
        assertTrue(functionDdl, functionDdl.contains("RETURNS numeric"));
        assertTrue(functionDdl, functionDdl.contains("LANGUAGE sql"));
        assertTrue(functionDdl, functionDdl.contains("$easyshell$"));
        assertTrue(functionDdl, functionDdl.contains("SELECT a + 1"));

        String procedureDdl = ShellJdbcRoutineDdlUtil.buildDdl("kingbasees", "\"public\".\"sp_p\"", "PROCEDURE",
                List.of(new RoutineParam("INOUT", "p", "text")),
                null, "BEGIN p := p || 'x'; END;", "plpgsql", null, null, null);
        assertTrue(procedureDdl, procedureDdl.startsWith("CREATE OR REPLACE PROCEDURE \"public\".\"sp_p\"(INOUT p text)"));
        assertFalse(procedureDdl, procedureDdl.contains("RETURNS"));
        assertTrue(procedureDdl, procedureDdl.contains("LANGUAGE plpgsql"));
        assertTrue(procedureDdl, procedureDdl.contains("BEGIN p := p || 'x'; END"));

        String conflictBody = "SELECT '$easyshell$'";
        String conflictDdl = ShellJdbcRoutineDdlUtil.buildDdl("opengauss", "\"public\".\"fn_c\"", "FUNCTION",
                List.of(), "text", conflictBody, "sql", null, null, null);
        assertTrue(conflictDdl, conflictDdl.contains("$es_routine$"));
        assertTrue(conflictDdl, conflictDdl.contains(conflictBody));
    }

    /**
     * 通用数据库：按标准 SQL 合成函数与过程。
     */
    @Test
    public void standardSynthesis() {
        String functionDdl = ShellJdbcRoutineDdlUtil.buildDdl("hsqldb", "PUBLIC.FN_X", "FUNCTION",
                List.of(new RoutineParam("IN", "a", "INTEGER")), "VARCHAR(20)",
                "RETURN CAST(a AS VARCHAR(20))", "SQL", null, null, null);
        assertTrue(functionDdl, functionDdl.startsWith("CREATE FUNCTION PUBLIC.FN_X(IN a INTEGER)"));
        assertTrue(functionDdl, functionDdl.contains("RETURNS VARCHAR(20)"));
        assertTrue(functionDdl, functionDdl.contains("LANGUAGE SQL"));
        assertTrue(functionDdl, functionDdl.contains("RETURN CAST(a AS VARCHAR(20))"));

        String procedureDdl = ShellJdbcRoutineDdlUtil.buildDdl("duckdb", "SP_X", "PROCEDURE",
                List.of(), null, "BEGIN END", null, null, null, null);
        assertTrue(procedureDdl, procedureDdl.startsWith("CREATE PROCEDURE SP_X()"));
        assertFalse(procedureDdl, procedureDdl.contains("RETURNS"));
        assertTrue(procedureDdl, procedureDdl.contains("BEGIN END"));

        assertNull(ShellJdbcRoutineDdlUtil.buildDdl("duckdb", null, "FUNCTION",
                List.of(), null, null, null, null, null, null));
    }

    /**
     * 已有完整 CREATE 定义识别与规整。
     */
    @Test
    public void createDdlDetection() {
        assertTrue(ShellJdbcRoutineDdlUtil.isCreateRoutineDdl("  CREATE PROCEDURE [dbo].[sp] AS SELECT 1"));
        assertTrue(ShellJdbcRoutineDdlUtil.isCreateRoutineDdl("create or replace function f() returns int ..."));
        assertFalse(ShellJdbcRoutineDdlUtil.isCreateRoutineDdl("SELECT a + 1"));
        assertFalse(ShellJdbcRoutineDdlUtil.isCreateRoutineDdl(null));
        assertEquals("CREATE FUNCTION f() RETURNS int RETURN 1",
                ShellJdbcRoutineDdlUtil.normalizeCreateRoutineDdl("  CREATE FUNCTION f() RETURNS int RETURN 1  \n"));
    }
}
