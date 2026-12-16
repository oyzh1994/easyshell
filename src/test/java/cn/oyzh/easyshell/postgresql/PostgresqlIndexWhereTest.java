package cn.oyzh.easyshell.postgresql;

import cn.oyzh.easyshell.postgresql.generator.table.PostgresqlTableAlertSqlGenerator;
import cn.oyzh.easyshell.postgresql.generator.table.PostgresqlTableCreateSqlGenerator;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.object.PostgresqlIndex;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTable;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;

/**
 * PostgreSQL 表设计索引条件（部分索引）测试。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class PostgresqlIndexWhereTest {

    @Test
    public void createTableEmitsPartialIndexWhere() {
        DBTableCreateParam<PostgresqlTable> param = createParam();
        String sql = String.join("\n", DBTableCreateSqlGenerator.generateSql(param, PostgresqlTableCreateSqlGenerator.class));
        assertTrue(sql, sql.contains("CREATE INDEX \"idx_a\" ON \"public\".\"t\" (\"a\") WHERE a > 0;"));
        assertFalse(sql, sql.contains("))"));
    }

    @Test
    public void alterTableEmitsPartialIndexWhere() {
        DBTableAlertParam<PostgresqlTable> param = new DBTableAlertParam<>(table());
        param.setIndexes(DBIndexs.of(List.of(index())));
        String sql = String.join("\n", DBTableAlertSqlGenerator.generateSql(param, PostgresqlTableAlertSqlGenerator.class));
        assertTrue(sql, sql.contains("CREATE INDEX \"idx_a\" ON \"public\".\"t\" (\"a\") WHERE a > 0;"));
        assertFalse(sql, sql.contains("))"));
    }

    @Test
    public void copyPreservesIndexWhere() {
        PostgresqlIndex target = new PostgresqlIndex();
        target.copy(index());
        assertEquals("a > 0;", target.getWhere());
    }

    private static DBTableCreateParam<PostgresqlTable> createParam() {
        PostgresqlTable table = table();
        DBTableCreateParam<PostgresqlTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        PostgresqlColumn column = new PostgresqlColumn("a");
        column.setType("INTEGER");
        column.initStatus();
        param.setColumns(DBColumns.of(List.of(column)));
        param.setIndexes(DBIndexs.of(List.of(index())));
        return param;
    }

    private static PostgresqlTable table() {
        PostgresqlTable table = new PostgresqlTable();
        table.setDbName("demo");
        table.setSchema("public");
        table.setName("t");
        return table;
    }

    private static PostgresqlIndex index() {
        PostgresqlIndex index = new PostgresqlIndex();
        index.setCreated(true);
        index.setName("idx_a");
        index.setColumns(List.of(new DBIndexColumn("a")));
        index.setWhere("a > 0;");
        index.initStatus();
        return index;
    }
}
