package cn.oyzh.easyshell.polardbx;

import cn.oyzh.easyshell.polardbx.generator.table.PolardbxTableAlertSqlGenerator;
import cn.oyzh.easyshell.polardbx.object.PolardbxCheck;
import cn.oyzh.easyshell.polardbx.object.PolardbxColumn;
import cn.oyzh.easyshell.polardbx.object.PolardbxTable;
import cn.oyzh.easyshell.util.polardbx.ShellPolardbxColumnUtil;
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
 * PolarDB-X 修改表时表选项（注释/字符集等）的分隔符测试。
 *
 * <p>与 MySQL 一致：表选项追加在变更子句之后，必须有逗号分隔，
 * 否则会生成 `CHECK (...)\n COMMENT = '...'` 这种非法语句。</p>
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class PolardbxTableAlterOptionSqlTest {

    /**
     * 注册方言字段定义（应用启动时由 EasyShellApp 注册）
     */
    @BeforeClass
    public static void initFields() {
        DBColumnFieldManager.registerInitializer(DBDialect.POLARDBX, ShellPolardbxColumnUtil::init);
    }

    /**
     * 新增字段 + 新增检查约束 + 表注释：注释前必须有逗号
     */
    @Test
    public void commentAfterCheckKeepsComma() {
        PolardbxColumn column = new PolardbxColumn("age");
        column.setType("int");
        column.setNullable(true);
        column.setCreated(true);

        String sql = this.sql(column, "111");

        assertTrue(sql, sql.contains("CHECK (age > 1),\n COMMENT = '111'"));
        assertFalse(sql, sql.contains("CHECK (age > 1)\n COMMENT"));
    }

    /**
     * 只改表注释：能正常生成单条子句
     */
    @Test
    public void commentOnlyKeepsSingleClause() {
        String sql = this.sql(null, "111");

        assertTrue(sql, sql.contains("COMMENT = '111'"));
        assertFalse(sql, sql.contains(",, "));
    }

    /**
     * 生成 SQL
     *
     * @param column  新增字段，可为 null
     * @param comment 表注释，可为 null
     * @return SQL 文本
     */
    private String sql(PolardbxColumn column, String comment) {
        PolardbxTable table = new PolardbxTable();
        table.setDbName("demo2");
        table.setName("t2");
        // 模拟从数据库读回的原始值（无注释）并建立原始快照；
        // ALTER 生成器只对相对原始快照发生变更的表选项生成 DDL
        table.setComment(null);
        table.commitCurrentData();
        if (comment != null) {
            table.setComment(comment);
        }

        DBTableAlertParam<PolardbxTable> param = new DBTableAlertParam<>(table);
        if (column != null) {
            param.setColumns(DBColumns.of(List.of(column)));
            PolardbxCheck check = new PolardbxCheck("check_age");
            check.setClause("age > 1");
            check.setCreated(true);
            param.setChecks(DBChecks.of(List.of(check)));
        }
        return String.join("\n", DBTableAlertSqlGenerator.generateSql(param, PolardbxTableAlertSqlGenerator.class));
    }
}
