package cn.oyzh.easyshell.postgresql.routine;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.routine.DBRoutineSchema;
import cn.oyzh.fx.db.object.DBObject;

import java.util.List;

/**
 * PostgreSQL存储程序结构
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class PostgresqlRoutineSchema extends DBObject implements DBRoutineSchema, ObjectComparator<PostgresqlRoutineSchema> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.POSTGRESQL;
    }

    /**
     * 参数列表
     */
    private List<PostgresqlRoutineParam> params;

    /**
     * 获取参数列表
     *
     * @return 参数列表
     */
    public List<PostgresqlRoutineParam> getParams() {
        return params;
    }

    /**
     * 设置参数列表
     *
     * @param params 参数列表
     */
    public void setParams(List<PostgresqlRoutineParam> params) {
        this.params = params;
    }

    @Override
    public boolean compare(PostgresqlRoutineSchema routine) {
        if (routine == null) {
            return false;
        }
        if (routine == this) {
            return true;
        }
        if (!StringUtil.equals(this.getSchema(), routine.getSchema())) {
            return false;
        }
        return StringUtil.equals(this.getName(), routine.getName());
    }
}
