package cn.oyzh.easyshell.greatsql;

import cn.oyzh.easyshell.greatsql.generator.table.GreatsqlTableAlertSqlGenerator;
import cn.oyzh.easyshell.greatsql.object.GreatsqlCheck;
import cn.oyzh.easyshell.greatsql.object.GreatsqlColumn;
import cn.oyzh.easyshell.greatsql.object.GreatsqlTable;
import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;

/**
 * GreatSQL 修改表时表选项（注释/字符集等）的分隔符测试。
 *
 * <p>表选项追加在字段、检查约束等变更子句之后，子句都以 ",\n" 结尾。
 * 之前提前删掉末尾逗号再追加表选项，会拼出</p>
 * <pre>
 * ADD CONSTRAINT `check_x` CHECK (age &gt; 1)
 * COMMENT = '111'
 * </pre>
 * <p>这种缺逗号的语句，GreatSQL 报 syntax error near 'COMMENT = ...'。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class GreatsqlTableAlterOptionSqlTest {

    /**
     * 注册方言字段定义（应用启动时由 EasyShellApp 注册）
     */
    @BeforeClass
    public static void initFields() {
        DBColumnFieldManager.registerInitializer(DBDialect.GREATSQL, ShellGreatsqlColumnUtil::init);
    }

    /**
     * 新增字段 + 新增检查约束 + 表注释：注释前必须有逗号
     */
    @Test
    public void commentAfterCheckKeepsComma() {
        GreatsqlColumn column = new GreatsqlColumn("age");
        column.setType("int");
        column.setNullable(true);
        column.setCreated(true);

        String sql = this.sql(column, "111", null);

        assertTrue(sql, sql.contains("CHECK (age > 1),\n COMMENT = '111'"));
        assertFalse(sql, sql.contains("CHECK (age > 1)\n COMMENT"));
    }

    /**
     * 只改表注释：能正常生成单条子句
     */
    @Test
    public void commentOnlyKeepsSingleClause() {
        String sql = this.sql(null, "111", null);

        assertTrue(sql, sql.contains("ALTER TABLE `demo2`.`t2`"));
        assertTrue(sql, sql.contains("COMMENT = '111'"));
        assertFalse(sql, sql.contains(",, "));
    }

    /**
     * 字符集与注释同时变更：两个表选项之间也要有逗号
     */
    @Test
    public void charsetAndCommentAreSeparated() {
        String sql = this.sql(null, "111", "utf8mb4");

        assertTrue(sql, sql.contains("CHARACTER SET = utf8mb4, COMMENT = '111'"));
    }

    /**
     * 生成 SQL
     *
     * @param column  新增字段，可为 null
     * @param comment 表注释，可为 null
     * @param charset 表字符集，可为 null
     * @return SQL 文本
     */
    private String sql(GreatsqlColumn column, String comment, String charset) {
        GreatsqlTable table = new GreatsqlTable();
        table.setDbName("demo2");
        table.setName("t2");
        // 模拟从数据库读回的原始值（无注释、无显式字符集）并建立原始快照；
        // ALTER 生成器只对相对原始快照发生变更的表选项生成 DDL
        table.setComment(null);
        table.setCharset(null);
        table.commitCurrentData();
        if (comment != null) {
            table.setComment(comment);
        }
        if (charset != null) {
            table.setCharset(charset);
        }

        DBTableAlertParam<GreatsqlTable> param = new DBTableAlertParam<>(table);
        if (column != null) {
            param.setColumns(DBColumns.of(List.of(column)));
            GreatsqlCheck check = new GreatsqlCheck("check_age");
            check.setClause("age > 1");
            check.setCreated(true);
            param.setChecks(DBChecks.of(List.of(check)));
        }
        return String.join("\n", DBTableAlertSqlGenerator.generateSql(param, GreatsqlTableAlertSqlGenerator.class));
    }
}
