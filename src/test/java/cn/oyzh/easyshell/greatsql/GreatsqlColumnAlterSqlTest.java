package cn.oyzh.easyshell.greatsql;

import cn.oyzh.easyshell.greatsql.generator.table.GreatsqlTableAlertSqlGenerator;
import cn.oyzh.easyshell.greatsql.object.GreatsqlColumn;
import cn.oyzh.easyshell.greatsql.object.GreatsqlTable;
import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlColumnUtil;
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
 * GreatSQL 修改字段时的类型定义测试。
 *
 * <p>字符串/二进制类型必须带长度：改类型时没填长度要回退推荐长度，
 * 否则会生成 `VARCHAR` 这种非法定义，GreatSQL 报
 * syntax error near 'NULL COMMENT ...'。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class GreatsqlColumnAlterSqlTest {

    /**
     * 注册方言字段定义（应用启动时由 EasyShellApp 注册）
     */
    @BeforeClass
    public static void initFields() {
        DBColumnFieldManager.registerInitializer(DBDialect.GREATSQL, ShellGreatsqlColumnUtil::init);
    }

    /**
     * 字符串类型缺长度时补推荐长度
     */
    @Test
    public void varcharWithoutSizeFallsBackToSuggestSize() {
        GreatsqlColumn column = this.changedColumn("log", "text", "varchar");

        String sql = this.sql(column);

        assertTrue(sql, sql.contains("`log` varchar(255)"));
        assertFalse(sql, sql.contains("`log` varchar "));
    }

    /**
     * 新建字段缺长度时同样补推荐长度
     */
    @Test
    public void createdVarcharWithoutSizeFallsBackToSuggestSize() {
        GreatsqlColumn column = new GreatsqlColumn("log");
        column.setType("varchar");
        column.setNullable(true);
        column.setCreated(true);

        String sql = this.sql(column);

        assertTrue(sql, sql.contains("`log` varchar(255)"));
    }

    /**
     * 不需要长度的类型不补长度
     */
    @Test
    public void textWithoutSizeKeepsNoSize() {
        GreatsqlColumn column = this.changedColumn("log", "varchar", "text");

        String sql = this.sql(column);

        assertTrue(sql, sql.contains("`log` text"));
        assertFalse(sql, sql.contains("`log` text("));
    }

    /**
     * 构造一个已存在字段，并把类型从 originalType 改成 newType（长度为 null）
     *
     * @param name         字段名
     * @param originalType 原始类型
     * @param newType      新类型
     * @return 字段
     */
    private GreatsqlColumn changedColumn(String name, String originalType, String newType) {
        GreatsqlColumn column = new GreatsqlColumn(name);
        column.setType(originalType);
        column.setNullable(true);
        // 建立原始快照后再改类型，模拟用户在设计页改类型
        column.initStatus();
        column.setType(newType);
        assertTrue(column.isChanged());
        return column;
    }

    /**
     * 生成 SQL
     *
     * @param column 字段
     * @return SQL 文本
     */
    private String sql(GreatsqlColumn column) {
        GreatsqlTable table = new GreatsqlTable();
        table.setDbName("demo2");
        table.setName("t_log");

        DBTableAlertParam<GreatsqlTable> param = new DBTableAlertParam<>(table);
        param.setColumns(DBColumns.of(List.of(column)));
        return String.join("\n", DBTableAlertSqlGenerator.generateSql(param, GreatsqlTableAlertSqlGenerator.class));
    }
}
