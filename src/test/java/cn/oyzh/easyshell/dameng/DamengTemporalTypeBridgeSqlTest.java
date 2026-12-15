package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.generator.table.DamengTableAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.object.DamengColumn;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;

/**
 * 达梦数值↔日期时间类型转换 SQL 回归测试。
 *
 * <p>达梦在表中有数据行时不允许直接 MODIFY 数值类型↔日期时间类型
 * （报 {@code [-6119] Invalid data type}），也不允许 CAST（{@code [-6120]}）。
 * 修复方式是先 MODIFY 成 VARCHAR 中转，再 MODIFY 成目标类型。本测试锁定：
 * 高精度数值↔日期必须生成 VARCHAR 中转两条语句且顺序正确；整数↔日期、
 * 数值↔数值、字符↔日期等达梦原生支持（或本就无需中转）的场景不得插入中转，
 * 避免误伤。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class DamengTemporalTypeBridgeSqlTest {

    @BeforeClass
    public static void initFields() {
        DBColumnFieldManager.registerInitializer(DBDialect.DAMENG, ShellDamengColumnUtil::init);
    }

    /**
     * DECIMAL→DATE：用户日志场景，必须先 VARCHAR 中转再改成 DATE
     */
    @Test
    public void decimalToDateUsesVarcharBridge() {
        DamengColumn column = changedColumn("aa1", "DECIMAL", "DATE");
        List<String> sqlList = generate(column);

        assertEquals("DECIMAL→DATE 应生成 VARCHAR 中转 + 目标类型两条语句，实际:\n" + sqlList,
                2, sqlList.size());
        assertTrue(sqlList.toString(), sqlList.get(0).contains("MODIFY \"aa1\" VARCHAR(255)"));
        assertTrue(sqlList.toString(), sqlList.get(1).contains("MODIFY \"aa1\" DATE"));
        assertFalse("中转语句不应出现目标类型 DATE", sqlList.get(0).contains("DATE"));
    }

    /**
     * NUMBER→TIMESTAMP：另一高精度数值 + 日期时间组合同样需要中转
     */
    @Test
    public void numberToTimestampUsesVarcharBridge() {
        List<String> sqlList = generate(changedColumn("c", "NUMBER", "TIMESTAMP"));
        assertEquals(2, sqlList.size());
        assertTrue(sqlList.toString(), sqlList.get(0).contains("VARCHAR(255)"));
        assertTrue(sqlList.toString(), sqlList.get(1).contains("MODIFY \"c\" TIMESTAMP"));
    }

    /**
     * DATE→DECIMAL：反向转换也必须中转
     */
    @Test
    public void dateToDecimalUsesVarcharBridge() {
        List<String> sqlList = generate(changedColumn("c", "DATE", "DECIMAL"));
        assertEquals(2, sqlList.size());
        assertTrue(sqlList.toString(), sqlList.get(0).contains("VARCHAR(255)"));
        assertTrue(sqlList.toString(), sqlList.get(1).contains("MODIFY \"c\" DECIMAL"));
    }

    /**
     * DECIMAL(22,4) 带精度类型名也能正确识别并中转
     */
    @Test
    public void sizedDecimalTypeStillBridges() {
        DamengColumn column = new DamengColumn("c");
        column.setType("DECIMAL");
        column.setSize(22);
        column.setDigits(4);
        column.setNullable(true);
        column.initStatus();
        column.setType("DATETIME");
        column.setChanged(true);

        List<String> sqlList = generate(column);
        assertEquals(2, sqlList.size());
        assertTrue(sqlList.toString(), sqlList.get(0).contains("VARCHAR(255)"));
        assertTrue(sqlList.toString(), sqlList.get(1).contains("MODIFY \"c\" DATETIME"));
    }

    /**
     * 整数→日期：达梦实测可直接 MODIFY，不应插入中转
     */
    @Test
    public void integerToDateDoesNotBridge() {
        List<String> sqlList = generate(changedColumn("c", "INT", "DATE"));
        String sql = String.join("\n", sqlList);
        assertEquals("INT→DATE 不应中转，实际:\n" + sql, 1, sqlList.size());
        assertTrue(sql, sqlList.get(0).contains("MODIFY \"c\" DATE"));
        assertFalse(sql, sql.contains("VARCHAR(255)"));
    }

    /**
     * 数值↔数值：无需中转
     */
    @Test
    public void numericToNumericDoesNotBridge() {
        List<String> sqlList = generate(changedColumn("c", "DECIMAL", "BIGINT"));
        String sql = String.join("\n", sqlList);
        assertEquals(1, sqlList.size());
        assertFalse(sql, sql.contains("VARCHAR(255)"));
    }

    /**
     * 字符↔日期：达梦原生支持，无需中转
     */
    @Test
    public void varcharToDateDoesNotBridge() {
        List<String> sqlList = generate(changedColumn("c", "VARCHAR", "DATE"));
        String sql = String.join("\n", sqlList);
        assertEquals(1, sqlList.size());
        assertFalse(sql, sql.contains("VARCHAR(255)"));
    }

    /**
     * 未变更类型：不产生 VARCHAR 中转（类型未变时仍按既有行为生成完整 MODIFY，但不插入中转）
     */
    @Test
    public void unchangedTypeDoesNotBridge() {
        DamengColumn column = new DamengColumn("c");
        column.setType("DECIMAL");
        column.setNullable(true);
        column.initStatus();
        column.setComment("changed only");
        column.setChanged(true);

        List<String> sqlList = generate(column);
        String sql = String.join("\n", sqlList);
        assertFalse("类型未变不应插入 VARCHAR 中转: " + sql, sql.contains("VARCHAR(255)"));
    }

    /**
     * 构造一个「类型变更」的列
     */
    private static DamengColumn changedColumn(String name, String original, String target) {
        DamengColumn column = new DamengColumn(name);
        column.setType(original);
        column.setNullable(true);
        column.initStatus();
        column.setType(target);
        column.setChanged(true);
        return column;
    }

    /**
     * 生成表修改 SQL
     */
    private static List<String> generate(DamengColumn column) {
        DamengTable table = new DamengTable();
        table.setSchema("DEMO");
        table.setName("t1");
        DBTableAlertParam<DamengTable> param = new DBTableAlertParam<>(table);
        param.setColumns(DBColumns.of(List.of(column)));
        return DBTableAlertSqlGenerator.generateSql(param, DamengTableAlertSqlGenerator.class);
    }
}
