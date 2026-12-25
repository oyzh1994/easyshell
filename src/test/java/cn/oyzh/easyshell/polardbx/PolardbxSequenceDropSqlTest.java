package cn.oyzh.easyshell.polardbx;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * PolarDB-X 删除序列 SQL 回归测试。
 *
 * <p>PolarDB-X 2.4.2 实测（容器内 A/B 对照）：{@code DROP SEQUENCE `name`} 与
 * {@code DROP SEQUENCE `db`.`name`} 都不报错，但序列不会被删除；只有
 * {@code USE db} 后使用裸标识符 {@code DROP SEQUENCE name} 才真正生效。
 * 因此常规序列名必须生成裸名，由连接切库保证作用域。</p>
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class PolardbxSequenceDropSqlTest {

    @Test
    public void dropSqlUsesBareSequenceName() {
        String sql = ShellPolardbxClient.buildDropSequenceSql("seq_object_id");

        assertEquals("DROP SEQUENCE seq_object_id", sql);
        assertTrue(sql.startsWith("DROP SEQUENCE"));
        assertFalse("DROP SEQUENCE 不能带反引号，否则 PolarDB-X 会静默不删除: " + sql,
                sql.contains("`"));
        assertFalse("DROP SEQUENCE 不能带库限定名: " + sql, sql.contains("."));
    }

    @Test
    public void dropSqlKeepsBareNameForDigitsAndDollar() {
        String sql = ShellPolardbxClient.buildDropSequenceSql("seq_object_id_clone_42972_clone_9cb6");

        assertEquals("DROP SEQUENCE seq_object_id_clone_42972_clone_9cb6", sql);
        assertFalse(sql.contains("`"));
        assertFalse(sql.contains("."));
    }

    @Test
    public void dropSqlFallsBackToQuotingForSpecialName() {
        // 含空白/连字符的名称无法作为裸标识符，只能回退引号形式；
        // 该形式在 PolarDB-X 2.4.2 可能仍不生效，由删除后的存在性回查抛出明确异常。
        String sql = ShellPolardbxClient.buildDropSequenceSql("seq-order id");

        assertEquals("DROP SEQUENCE `seq-order id`", sql);
        assertFalse(sql.contains("demo"));
    }
}
