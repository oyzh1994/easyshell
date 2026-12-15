package cn.oyzh.easyshell.mariadb.generator.event;

import java.util.Locale;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSqlGenerator;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.param.DBEventCreateParam;
import cn.oyzh.fx.db.util.DBUtil;

/**
 * MariaDB创建事件SQL生成器
 *
 * @author oyzh
 * @since 2026-12-07
 */
public class MariadbEventCreateSqlGenerator extends DBSqlGenerator {
    public MariadbEventCreateSqlGenerator( ) {
        super(DBDialect.MARIADB);
    }

    /**
     * 生成SQL片段
     *
     * @param param 创建事件参数
     */
    private void _generate(DBEventCreateParam<?> param) {
        DBDialect dialect = this.getDialect();
        DBEvent event = param.event();
        String dbName = param.getDbName() == null ? event.getDbName() : param.getDbName();
        StringBuilder sql = this.sqlBuilder;
        sql.append("CREATE");
        if (StringUtil.isNotBlank(event.getDefiner())) {
            sql.append(" DEFINER = ").append(event.getDefiner());
        }
        sql.append(" EVENT ").append(DBUtil.wrap(dbName, event.getName(), dialect));
        sql.append("\nON SCHEDULE ");
        if (event.isOnTimeType()) {
            sql.append("AT ").append(event.executeAt(dialect));
            sql.append(intervalClause(event.getIntervalValue(), event.getIntervalField()));
        } else {
            sql.append("\nEVERY '").append(event.getIntervalValue()).append("' ").append(event.getIntervalField());
            if (event.getStarts() != null) {
                sql.append(" STARTS ").append(event.starts(dialect));
                sql.append(intervalClause(event.getStartIntervalValue(), event.getStartIntervalField()));
            }
            if (event.getEnds() != null) {
                sql.append(" ENDS ").append(event.ends(dialect));
                sql.append(intervalClause(event.getEndIntervalValue(), event.getEndIntervalField()));
            }
        }
        if (event.getOnCompletion() != null) {
            sql.append(" \nON COMPLETION ").append(event.getOnCompletion());
        }
        String status = statusClause(event);
        if (status != null) {
            sql.append(" \n").append(status);
        }
        if (event.getComment() != null) {
            sql.append(" \nCOMMENT ").append(DBUtil.wrapData(event.getComment(), dialect));
        }
        if (event.getDefinition() != null) {
            sql.append(" \nDO ").append(event.getDefinition());
        }
    }

    /**
     * 生成事件间隔子句
     *
     * @param value 间隔值
     * @param field 间隔单位
     * @return 间隔子句，无有效间隔时返回空串
     */
    private static String intervalClause(Integer value, String field) {
        if (value == null || value <= 0 || StringUtil.isBlank(field)) {
            return "";
        }
        return " + INTERVAL '" + value + "' " + field;
    }

    /**
     * 生成事件状态子句
     *
     * @param event 事件
     * @return 状态子句，无状态时返回 {@code null}
     */
    private static String statusClause(DBEvent event) {
        String status = event.getEventStatus();
        if (StringUtil.isBlank(status)) {
            return null;
        }
        if (StringUtil.equalsIgnoreCase(status, "ENABLED")) {
            return "ENABLE";
        }
        if (StringUtil.equalsIgnoreCase(status, "DISABLED")) {
            return "DISABLE";
        }
        if (StringUtil.containsIgnoreCase(status, "SLAVE")) {
            return "DISABLE ON SLAVE";
        }
        return status.toUpperCase(Locale.ROOT);
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建事件参数
     * @return SQL语句
     */
    public String generateSingle(DBEventCreateParam<?> param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建事件参数
     * @return SQL语句
     */
    public static String generateSqlSingle(DBEventCreateParam<?> param) {
        return new MariadbEventCreateSqlGenerator().generateSingle(param);
    }

    /**
     * 生成克隆事件语句
     *
     * @param createSql 原建事件语句
     * @param dbName    库名称
     * @param eventName 原事件名称
     * @param newName   新事件名称
     * @return SQL 语句
     */
    public static String generateCloneSql(String createSql, String dbName, String eventName, String newName) {
        String sql = createSql;
        sql = sql.replace("EVENT " + DBUtil.wrap(eventName, DBDialect.MARIADB),
                "EVENT " + DBUtil.wrap(newName, DBDialect.MARIADB));
        sql = sql.replace("EVENT " + DBUtil.wrap(dbName, eventName, DBDialect.MARIADB),
                "EVENT " + DBUtil.wrap(dbName, newName, DBDialect.MARIADB));
        return sql;
    }
}
