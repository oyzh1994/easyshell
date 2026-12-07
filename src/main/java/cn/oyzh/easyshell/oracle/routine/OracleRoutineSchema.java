package cn.oyzh.easyshell.oracle.routine;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.routine.DBRoutineSchema;
import cn.oyzh.fx.db.object.DBObject;

import java.util.List;

/**
 * Oracle存储程序结构
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class OracleRoutineSchema extends DBObject implements DBRoutineSchema, ObjectComparator<OracleRoutineSchema> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.ORACLE;
    }

    /**
     * 参数列表
     */
    private List<OracleRoutineParam> params;

    /**
     * 获取参数列表
     *
     * @return 参数列表
     */
    public List<OracleRoutineParam> getParams() {
        return params;
    }

    /**
     * 设置参数列表
     *
     * @param params 参数列表
     */
    public void setParams(List<OracleRoutineParam> params) {
        this.params = params;
    }

    @Override
    public boolean compare(OracleRoutineSchema routine) {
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
