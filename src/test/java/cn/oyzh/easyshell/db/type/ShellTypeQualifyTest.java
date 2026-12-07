package cn.oyzh.easyshell.db.type;

import cn.oyzh.fx.db.DBDialect;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * 类型语句模式限定测试。
 * <p>
 * SQL Server 的 JDBC 连接无法通过 {@code setSchema} 切换默认模式，设计页提交的未限定
 * {@code CREATE TYPE} 会被建到登录默认模式（通常是 dbo）。这里固定补全限定名的规则。
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class ShellTypeQualifyTest {

    /**
     * 未限定的建类型语句补全模式
     */
    @Test
    public void unqualifiedCreateTypeGetsSchema() {
        String sql = "CREATE TYPE ssn FROM varchar(11) NOT NULL";
        assertEquals("CREATE TYPE [EASYSHELL_SRC].[ssn] FROM varchar(11) NOT NULL",
                ShellTypeHelper.qualifySchema(sql, "EASYSHELL_SRC", DBDialect.SQLSERVER));
    }

    /**
     * 已带模式限定的语句保持不变
     */
    @Test
    public void qualifiedCreateTypeKeepsSchema() {
        String sql = "CREATE TYPE [dbo].[ssn] FROM varchar(11) NOT NULL";
        assertEquals(sql, ShellTypeHelper.qualifySchema(sql, "EASYSHELL_SRC", DBDialect.SQLSERVER));
    }

    /**
     * 表类型只限定类型名，列定义保持原样
     */
    @Test
    public void tableTypeOnlyQualifiesTypeName() {
        String sql = "CREATE TYPE phone_list AS TABLE ([phone] varchar(20) NOT NULL)";
        assertEquals("CREATE TYPE [EASYSHELL_SRC].[phone_list] AS TABLE ([phone] varchar(20) NOT NULL)",
                ShellTypeHelper.qualifySchema(sql, "EASYSHELL_SRC", DBDialect.SQLSERVER));
    }

    /**
     * 包裹符形式的未限定名称同样补全
     */
    @Test
    public void bracketedNameGetsSchema() {
        String sql = "CREATE TYPE [ssn] FROM varchar(11) NOT NULL";
        assertEquals("CREATE TYPE [EASYSHELL_SRC].[ssn] FROM varchar(11) NOT NULL",
                ShellTypeHelper.qualifySchema(sql, "EASYSHELL_SRC", DBDialect.SQLSERVER));
    }

    /**
     * 删除语句同样补全模式
     */
    @Test
    public void unqualifiedDropTypeGetsSchema() {
        assertEquals("DROP TYPE [EASYSHELL_SRC].[ssn]",
                ShellTypeHelper.qualifySchema("DROP TYPE ssn", "EASYSHELL_SRC", DBDialect.SQLSERVER));
    }

    /**
     * 非模式对象语句不受影响
     * <p>
     * 表/视图等对象族同样会补模式（见 {@code ShellDdlQualifyTest}），这里只固定
     * 库、模式本体这类不能被补全的语句。
     */
    @Test
    public void otherStatementIsUntouched() {
        String sql = "CREATE DATABASE demo";
        assertEquals(sql, ShellTypeHelper.qualifySchema(sql, "EASYSHELL_SRC", DBDialect.SQLSERVER));
        String schemaSql = "CREATE SCHEMA demo";
        assertEquals(schemaSql, ShellTypeHelper.qualifySchema(schemaSql, "EASYSHELL_SRC", DBDialect.SQLSERVER));
    }

    /**
     * 模式为空时原样返回
     */
    @Test
    public void blankSchemaIsUntouched() {
        String sql = "CREATE TYPE ssn FROM varchar(11) NOT NULL";
        assertEquals(sql, ShellTypeHelper.qualifySchema(sql, null, DBDialect.SQLSERVER));
        assertEquals(sql, ShellTypeHelper.qualifySchema(sql, " ", DBDialect.SQLSERVER));
    }

    /**
     * 列表批量处理保持顺序
     */
    @Test
    public void listQualifiesInOrder() {
        List<String> result = ShellTypeHelper.qualifySchema(List.of(
                "CREATE TYPE ssn FROM varchar(11) NOT NULL",
                "DROP TYPE ssn"), "EASYSHELL_SRC", DBDialect.SQLSERVER);
        assertEquals("[CREATE TYPE [EASYSHELL_SRC].[ssn] FROM varchar(11) NOT NULL, DROP TYPE [EASYSHELL_SRC].[ssn]]",
                result.toString());
    }
}
