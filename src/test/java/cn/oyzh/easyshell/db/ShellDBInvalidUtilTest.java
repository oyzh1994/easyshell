package cn.oyzh.easyshell.db;

import cn.oyzh.easyshell.postgresql.object.PostgresqlCheck;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.object.PostgresqlForeignKey;
import cn.oyzh.easyshell.postgresql.object.PostgresqlIndex;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTrigger;
import cn.oyzh.easyshell.sqlserver.object.SqlServerColumn;
import cn.oyzh.easyshell.sqlserver.object.SqlServerIndex;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 表设计页无效项提示测试
 * <p>
 * 保存前的校验提示必须指出具体是哪个对象：有名称用名称（列名、索引名、外键名、触发器名、
 * 检查约束名），名称为空时用该行在设计页表格中的行号定位。只提示「无效列」时用户无法
 * 判断该改哪一行。
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class ShellDBInvalidUtilTest {

    /**
     * 有名称的列，提示里出现列名
     */
    @Test
    public void namedColumnReportsColumnName() {
        PostgresqlColumn column = new PostgresqlColumn();
        column.setName("user_name");
        List<PostgresqlColumn> columns = new ArrayList<>();
        columns.add(column);
        String message = ShellDBInvalidUtil.invalidColumn(column, columns);
        assertTrue(message, message.contains("user_name"));
    }

    /**
     * 名称为空的列，提示里用行号定位（该列是列表中的第 2 行）
     */
    @Test
    public void unnamedColumnReportsRowNumber() {
        PostgresqlColumn first = new PostgresqlColumn();
        first.setName("id");
        PostgresqlColumn second = new PostgresqlColumn();
        second.setName("");
        List<PostgresqlColumn> columns = new ArrayList<>();
        columns.add(first);
        columns.add(second);
        String message = ShellDBInvalidUtil.invalidColumn(second, columns);
        assertFalse(message, message.contains("id"));
        assertTrue(message, message.contains("2"));
    }

    /**
     * 两个同类型对象同在列表中时按引用定位，不会都报成第一行
     */
    @Test
    public void unnamedObjectsAreLocatedByReference() {
        PostgresqlColumn first = new PostgresqlColumn();
        PostgresqlColumn second = new PostgresqlColumn();
        List<PostgresqlColumn> columns = new ArrayList<>();
        columns.add(first);
        columns.add(second);
        assertTrue(ShellDBInvalidUtil.invalidColumn(first, columns).contains("1"));
        assertTrue(ShellDBInvalidUtil.invalidColumn(second, columns).contains("2"));
    }

    /**
     * 索引提示带索引名称（跨方言共用同一套提示）
     */
    @Test
    public void namedIndexReportsIndexName() {
        PostgresqlIndex index = new PostgresqlIndex();
        index.setName("idx_user_name");
        List<PostgresqlIndex> indexes = new ArrayList<>();
        indexes.add(index);
        assertTrue(ShellDBInvalidUtil.invalidIndex(index, indexes).contains("idx_user_name"));

        SqlServerIndex sqlServerIndex = new SqlServerIndex();
        sqlServerIndex.setName("IX_USER_NAME");
        List<SqlServerIndex> sqlServerIndexes = new ArrayList<>();
        sqlServerIndexes.add(sqlServerIndex);
        assertTrue(ShellDBInvalidUtil.invalidIndex(sqlServerIndex, sqlServerIndexes).contains("IX_USER_NAME"));
    }

    /**
     * 外键、触发器、检查约束同样带具体名称
     */
    @Test
    public void otherFamiliesReportTheirNames() {
        PostgresqlForeignKey foreignKey = new PostgresqlForeignKey();
        foreignKey.setName("fk_dept");
        List<PostgresqlForeignKey> foreignKeys = new ArrayList<>();
        foreignKeys.add(foreignKey);
        assertTrue(ShellDBInvalidUtil.invalidForeignKey(foreignKey, foreignKeys).contains("fk_dept"));

        PostgresqlTrigger trigger = new PostgresqlTrigger();
        trigger.setName("trg_audit");
        List<PostgresqlTrigger> triggers = new ArrayList<>();
        triggers.add(trigger);
        assertTrue(ShellDBInvalidUtil.invalidTrigger(trigger, triggers).contains("trg_audit"));

        PostgresqlCheck check = new PostgresqlCheck();
        check.setName("ck_age");
        List<PostgresqlCheck> checks = new ArrayList<>();
        checks.add(check);
        assertTrue(ShellDBInvalidUtil.invalidCheck(check, checks).contains("ck_age"));
    }

    /**
     * 名称首尾空白按未命名处理，避免提示里出现空白名称
     */
    @Test
    public void blankNameFallsBackToRowNumber() {
        SqlServerColumn column = new SqlServerColumn();
        column.setName("   ");
        List<SqlServerColumn> columns = new ArrayList<>();
        columns.add(column);
        String message = ShellDBInvalidUtil.invalidColumn(column, columns);
        assertTrue(message, message.contains("1"));
        assertFalse(message, message.contains("   "));
    }
}
