package cn.oyzh.easyshell.polardbx;

import cn.oyzh.easyshell.polardbx.generator.table.PolardbxTableAlertSqlGenerator;
import cn.oyzh.easyshell.polardbx.object.PolardbxColumn;
import cn.oyzh.easyshell.polardbx.object.PolardbxTable;
import cn.oyzh.easyshell.util.polardbx.ShellPolardbxColumnUtil;
import cn.oyzh.fx.db.DBDialect;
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
 * PolarDB-X 修改字段时的类型定义测试。
 *
 * <p>与 MySQL 一致：字符串类型缺长度要回退推荐长度，
 * 否则会生成 `VARCHAR` 这种非法定义。</p>
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class PolardbxColumnAlterSqlTest {

    /**
     * 注册方言字段定义（应用启动时由 EasyShellApp 注册）
     */
    @BeforeClass
    public static void initFields() {
        DBColumnFieldManager.registerInitializer(DBDialect.POLARDBX, ShellPolardbxColumnUtil::init);
    }

    /**
     * 字符串类型缺长度时补推荐长度
     */
    @Test
    public void varcharWithoutSizeFallsBackToSuggestSize() {
        PolardbxColumn column = new PolardbxColumn("log");
        column.setType("text");
        column.setNullable(true);
        column.initStatus();
        column.setType("varchar");
        assertTrue(column.isChanged());

        PolardbxTable table = new PolardbxTable();
        table.setDbName("demo2");
        table.setName("t_log");
        DBTableAlertParam<PolardbxTable> param = new DBTableAlertParam<>(table);
        param.setColumns(DBColumns.of(List.of(column)));

        String sql = String.join("\n", DBTableAlertSqlGenerator.generateSql(param, PolardbxTableAlertSqlGenerator.class));

        assertTrue(sql, sql.contains("`log` varchar(255)"));
        assertFalse(sql, sql.contains("`log` varchar "));
    }
}
