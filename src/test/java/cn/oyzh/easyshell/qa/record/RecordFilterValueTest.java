package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.dameng.object.DamengRecordFilter;
import cn.oyzh.easyshell.db2.object.Db2RecordFilter;
import cn.oyzh.easyshell.h2.object.H2RecordFilter;
import cn.oyzh.easyshell.kingbase.object.KingbaseRecordFilter;
import cn.oyzh.easyshell.mariadb.object.MariadbRecordFilter;
import cn.oyzh.easyshell.mysql.object.MysqlRecordFilter;
import cn.oyzh.easyshell.oracle.object.OracleRecordFilter;
import cn.oyzh.easyshell.opengauss.object.OpenGaussRecordFilter;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRecordFilter;
import cn.oyzh.easyshell.sqlite.object.SQLiteRecordFilter;
import cn.oyzh.easyshell.sqlserver.object.SqlServerRecordFilter;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.condition.DBEqCondition;
import cn.oyzh.fx.db.record.DBRecordFilter;
import org.junit.Test;

import java.lang.reflect.Method;

import static org.junit.Assert.assertEquals;

/**
 * 记录过滤器取值语义回归：没有 UI 值控件时必须返回 setValue() 的值。
 *
 * <p>历史缺陷：部分方言在 valueBox 为 null 时返回 condition.getValue()（即 "=" 等运算符文本），
 * 会生成 NAME = '='、BETWEEN null 这类错误 SQL。这里不连库直接锁住该行为。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class RecordFilterValueTest {

    /**
     * 覆盖全部接入记录页的 SQL 方言。
     */
    @Test
    public void explicitValueIsUsedWhenNoUiControlExists() throws Exception {
        assertExplicitValue(new H2RecordFilter(), DBDialect.H2);
        assertExplicitValue(new SQLiteRecordFilter(), DBDialect.SQLITE);
        assertExplicitValue(new PostgresqlRecordFilter(), DBDialect.POSTGRESQL);
        assertExplicitValue(new OpenGaussRecordFilter(), DBDialect.OPENGAUSS);
        assertExplicitValue(new KingbaseRecordFilter(), DBDialect.KINGBASE);
        assertExplicitValue(new MysqlRecordFilter(), DBDialect.MYSQL);
        assertExplicitValue(new MariadbRecordFilter(), DBDialect.MARIADB);
        assertExplicitValue(new SqlServerRecordFilter(), DBDialect.SQLSERVER);
        assertExplicitValue(new OracleRecordFilter(), DBDialect.ORACLE);
        assertExplicitValue(new Db2RecordFilter(), DBDialect.DB2);
        assertExplicitValue(new DamengRecordFilter(), DBDialect.DAMENG);
    }

    private static void assertExplicitValue(DBRecordFilter filter, DBDialect dialect) throws Exception {
        // setCondition 是各方言具体类的方法，基类 DBRecordFilter 未声明。
        Method setter = filter.getClass().getMethod("setCondition", DBCondition.class);
        setter.invoke(filter, DBEqCondition.of(dialect));
        filter.setValue("beta");
        assertEquals("方言 " + dialect + " 应返回显式设置的值", "beta", filter.value());
    }
}
