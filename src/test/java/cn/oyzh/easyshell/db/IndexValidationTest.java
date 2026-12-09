package cn.oyzh.easyshell.db;

import cn.oyzh.easyshell.dameng.object.DamengIndex;
import cn.oyzh.easyshell.oracle.object.OracleIndex;
import cn.oyzh.easyshell.postgresql.object.PostgresqlIndex;
import cn.oyzh.easyshell.sqlserver.object.SqlServerIndex;
import cn.oyzh.fx.db.index.DBIndex;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 索引必填校验测试。
 */
public class IndexValidationTest {

    /**
     * 设计页不展示索引类型的方言，名称与字段齐全即通过校验
     */
    @Test
    public void indexesWithoutTypeColumnValidateByNameAndColumns() {
        assertValid(new PostgresqlIndex());
        assertValid(new OracleIndex());
        assertValid(new SqlServerIndex());
        assertValid(new DamengIndex());
    }

    /**
     * 缺少字段仍应校验失败
     */
    @Test
    public void indexWithoutColumnsIsStillInvalid() {
        PostgresqlIndex index = new PostgresqlIndex();
        index.setName("idx_user_name");
        assertTrue(index.isInvalid());
    }

    /**
     * 构造有效索引并断言通过校验
     *
     * @param index 索引
     */
    private static void assertValid(DBIndex index) {
        index.setName("idx_user_name");
        index.addColumn("user_name");
        assertFalse(index.getClass().getSimpleName(), index.isInvalid());
    }
}
