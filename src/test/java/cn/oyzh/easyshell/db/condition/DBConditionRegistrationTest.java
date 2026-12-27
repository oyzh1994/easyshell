package cn.oyzh.easyshell.db.condition;

import cn.oyzh.easyshell.db2.condition.Db2ConditionUtil;
import cn.oyzh.easyshell.h2.condition.H2ConditionUtil;
import cn.oyzh.easyshell.mariadb.condition.MariadbConditionUtil;
import cn.oyzh.easyshell.mysql.condition.MysqlConditionUtil;
import cn.oyzh.easyshell.oracle.condition.OracleConditionUtil;
import cn.oyzh.easyshell.postgresql.condition.PostgresqlConditionUtil;
import cn.oyzh.easyshell.sqlite.condition.SQLiteConditionUtil;
import cn.oyzh.easyshell.sqlserver.condition.SqlServerConditionUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.condition.DBConditionManager;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * SQL数据库通用条件注册测试。
 *
 * @author oyzh
 * @since 2026-11-30
 */
public class DBConditionRegistrationTest {

    /**
     * 执行registersCommonConditionsForEverySQLDialect处理
     */
    @Test
    public void registersCommonConditionsForEverySqlDialect() {
        Db2ConditionUtil.ensureRegistered();
        H2ConditionUtil.ensureRegistered();
        MariadbConditionUtil.ensureRegistered();
        MysqlConditionUtil.ensureRegistered();
        OracleConditionUtil.ensureRegistered();
        PostgresqlConditionUtil.ensureRegistered();
        SQLiteConditionUtil.ensureRegistered();
        SqlServerConditionUtil.ensureRegistered();

        for (DBDialect dialect : List.of(
                DBDialect.DB2,
                DBDialect.H2,
                DBDialect.MARIADB,
                DBDialect.MYSQL,
                DBDialect.ORACLE,
                DBDialect.POSTGRESQL,
                DBDialect.SQLITE,
                DBDialect.SQLSERVER)) {
            List<DBCondition> conditions = DBConditionManager.conditions(dialect);
            assertEquals(dialect.name(), 20, conditions.size());
            assertTrue(dialect.name(), conditions.stream()
                    .allMatch(condition -> condition.getDialect() == dialect));
        }
    }
}
