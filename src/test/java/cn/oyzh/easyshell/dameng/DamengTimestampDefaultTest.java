package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.generator.table.DamengTableAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.object.DamengColumn;
import cn.oyzh.easyshell.dameng.object.DamengRecord;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.record.DBRecordData;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;

/**
 * 达梦时间戳默认值回归测试。
 *
 * <p>达梦 ALL_TAB_COLUMNS.DATA_DEFAULT 把 {@code DEFAULT CURRENT_TIMESTAMP} 原样回读为
 * 无括号的 {@code CURRENT_TIMESTAMP}。若只识别带括号写法，裸写法会落到 wrapData 被包成
 * {@code 'CURRENT_TIMESTAMP'} 字符串字面量，ALTER ... MODIFY 时报「DEFAULT约束表达式无效」；
 * 记录插入也会把该字面量写进 INSERT。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class DamengTimestampDefaultTest {

    @BeforeClass
    public static void initFields() {
        DBColumnFieldManager.registerInitializer(DBDialect.DAMENG, ShellDamengColumnUtil::init);
    }

    /**
     * DATA_DEFAULT 回读的裸 CURRENT_TIMESTAMP：默认值修正后仍是不加引号的函数表达式
     */
    @Test
    public void bareCurrentTimestampIsNotQuoted() {
        DamengColumn column = timestampColumn();
        column.setDefaultValue("CURRENT_TIMESTAMP");
        assertEquals("CURRENT_TIMESTAMP", column.getDefaultValueFix());
    }

    /**
     * 带括号的 CURRENT_TIMESTAMP() 归一成不带引号的函数表达式
     */
    @Test
    public void parenthesizedCurrentTimestampIsNotQuoted() {
        DamengColumn column = timestampColumn();
        column.setDefaultValue("CURRENT_TIMESTAMP()");
        assertEquals("CURRENT_TIMESTAMP", column.getDefaultValueFix());
    }

    /**
     * 生成 ALTER MODIFY 语句时，默认值不得被引号包住
     */
    @Test
    public void alertSqlKeepsCurrentTimestampUnquoted() {
        DamengColumn column = timestampColumn();
        column.initStatus();
        column.setDefaultValue("CURRENT_TIMESTAMP");
        column.setChanged(true);

        DamengTable table = new DamengTable();
        table.setSchema("DEMO");
        table.setName("object_test");
        DBTableAlertParam<DamengTable> param = new DBTableAlertParam<>(table);
        param.setColumns(DBColumns.of(List.of(column)));

        List<String> sqlList = DBTableAlertSqlGenerator.generateSql(param, DamengTableAlertSqlGenerator.class);
        String sql = String.join("\n", sqlList);
        assertTrue(sql, sql.contains("DEFAULT CURRENT_TIMESTAMP"));
        assertFalse("默认值不应被引号包成字符串字面量，实际 SQL:\n" + sql,
                sql.contains("DEFAULT 'CURRENT_TIMESTAMP'"));
    }

    /**
     * 记录默认值是时间戳函数时不能当字面量写进 INSERT（裸写法与带括号写法都要跳过）
     */
    @Test
    public void recordDataSkipsCurrentTimestampDefault() {
        for (String value : List.of("CURRENT_TIMESTAMP", "CURRENT_TIMESTAMP()")) {
            DamengColumn id = new DamengColumn("id");
            id.setType("INT");
            id.setDefaultValue(null);
            DamengColumn createdAt = timestampColumn();
            createdAt.setDefaultValue(value);

            DamengRecord record = new DamengRecord(List.of(id, createdAt));
            record.putValue("id", 1);
            record.putValue("created_at", value);
            DBRecordData data = record.getRecordData();

            assertTrue(data.columns().contains("id"));
            assertFalse("时间戳默认值不应写入 INSERT，value=" + value, data.columns().contains("created_at"));
        }
    }

    private static DamengColumn timestampColumn() {
        DamengColumn column = new DamengColumn("created_at");
        column.setType("TIMESTAMP");
        column.setSchema("DEMO");
        column.setTableName("object_test");
        column.setNullable(true);
        return column;
    }
}
