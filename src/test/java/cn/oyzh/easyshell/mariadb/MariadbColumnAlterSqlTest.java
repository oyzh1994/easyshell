package cn.oyzh.easyshell.mariadb;

import cn.oyzh.easyshell.mariadb.generator.table.MariadbTableAlertSqlGenerator;
import cn.oyzh.easyshell.mariadb.object.MariadbColumn;
import cn.oyzh.easyshell.mariadb.object.MariadbTable;
import cn.oyzh.easyshell.util.mariadb.ShellMariadbColumnUtil;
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
 * MariaDB 修改字段时的类型定义测试。
 *
 * <p>与 MySQL 一致：字符串类型缺长度要回退推荐长度，
 * 否则会生成 `VARCHAR` 这种非法定义。</p>
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class MariadbColumnAlterSqlTest {

    /**
     * 注册方言字段定义（应用启动时由 EasyShellApp 注册）
     */
    @BeforeClass
    public static void initFields() {
        DBColumnFieldManager.registerInitializer(DBDialect.MARIADB, ShellMariadbColumnUtil::init);
    }

    /**
     * 字符串类型缺长度时补推荐长度
     */
    @Test
    public void varcharWithoutSizeFallsBackToSuggestSize() {
        MariadbColumn column = new MariadbColumn("log");
        column.setType("text");
        column.setNullable(true);
        column.initStatus();
        column.setType("varchar");
        assertTrue(column.isChanged());

        MariadbTable table = new MariadbTable();
        table.setDbName("demo2");
        table.setName("t_log");
        DBTableAlertParam<MariadbTable> param = new DBTableAlertParam<>(table);
        param.setColumns(DBColumns.of(List.of(column)));

        String sql = String.join("\n", DBTableAlertSqlGenerator.generateSql(param, MariadbTableAlertSqlGenerator.class));

        assertTrue(sql, sql.contains("`log` varchar(255)"));
        assertFalse(sql, sql.contains("`log` varchar "));
    }
}
