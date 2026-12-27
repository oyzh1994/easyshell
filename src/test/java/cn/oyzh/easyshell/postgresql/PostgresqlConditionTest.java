package cn.oyzh.easyshell.postgresql;

import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRecordFilter;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.condition.DBBetweenCondition;
import cn.oyzh.fx.db.condition.DBContainsCondition;
import cn.oyzh.fx.db.condition.DBEmptyCondition;
import cn.oyzh.fx.db.condition.DBEndWithCondition;
import cn.oyzh.fx.db.condition.DBEqCondition;
import cn.oyzh.fx.db.condition.DBInListCondition;
import cn.oyzh.fx.db.condition.DBNotBetweenCondition;
import cn.oyzh.fx.db.condition.DBNotContainsCondition;
import cn.oyzh.fx.db.condition.DBNotEndWithCondition;
import cn.oyzh.fx.db.condition.DBNotInListCondition;
import cn.oyzh.fx.db.condition.DBNotStartWithCondition;
import cn.oyzh.fx.db.condition.DBNullCondition;
import cn.oyzh.fx.db.condition.DBStartWithCondition;
import cn.oyzh.fx.db.util.DBUtil;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * PostgresqlConditionTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-12
 */
public class PostgresqlConditionTest {

    /**
     * 执行reusesBase条件Design处理
     */
    @Test
    public void reusesBaseConditionDesign() {
        DBDialect dialect = DBDialect.POSTGRESQL;
        assertEquals("= 'a'", DBEqCondition.of(dialect).wrapCondition("name", "a"));
        assertEquals("LIKE '%a%'", DBContainsCondition.of(dialect).wrapCondition("name", "a"));
        assertEquals("NOT LIKE '%a%'", DBNotContainsCondition.of(dialect).wrapCondition("name", "a"));
        assertEquals("IS NULL", DBNullCondition.of(dialect).wrapCondition("name", "IS NULL"));
        assertEquals("=''", DBEmptyCondition.of(dialect).wrapCondition("name", "=''"));
        assertEquals("LIKE 'a%'", DBStartWithCondition.of(dialect).wrapCondition("name", "a"));
        assertEquals("LIKE '%a'", DBEndWithCondition.of(dialect).wrapCondition("name", "a"));
        assertEquals("BETWEEN 1 AND 9", DBBetweenCondition.of(dialect).wrapCondition("age", List.of(1, 9)));
        assertEquals("NOT BETWEEN 1 AND 9", DBNotBetweenCondition.of(dialect).wrapCondition("age", List.of(1, 9)));
        assertEquals("IN ('a', 'b')", DBInListCondition.of(dialect).wrapCondition("name", "a,b"));
        assertEquals("NOT IN ('a', 'b')", DBNotInListCondition.of(dialect).wrapCondition("name", "a,b"));
        assertEquals(dialect, DBEqCondition.of(dialect).getDialect());
    }

    /**
     * 执行negativeConditionsExtendPositiveConditions处理
     */
    @Test
    public void negativeConditionsExtendPositiveConditions() {
        DBDialect dialect = DBDialect.POSTGRESQL;
        assertTrue(DBNotContainsCondition.of(dialect) instanceof DBContainsCondition);
        assertTrue(DBNotBetweenCondition.of(dialect) instanceof DBBetweenCondition);
        assertTrue(DBNotInListCondition.of(dialect) instanceof DBInListCondition);
        assertTrue(DBNotStartWithCondition.of(dialect) instanceof DBStartWithCondition);
        assertTrue(DBNotEndWithCondition.of(dialect) instanceof DBEndWithCondition);
    }

    /**
     * 执行buildsCompleteContains条件处理
     *
     * @throws Exception 异常
     */
    @Test
    public void buildsCompleteContainsCondition() throws Exception {
        PostgresqlRecordFilter filter = new PostgresqlRecordFilter() {
            @Override
            public Object value() {
                return "1";
            }
        };
        filter.setColumn(new PostgresqlColumn("id"));
        filter.setCondition(DBContainsCondition.of(DBDialect.POSTGRESQL));

        assertEquals("\"id\" LIKE '%1%'", DBUtil.buildCondition(List.of(filter)).trim());
    }
}
