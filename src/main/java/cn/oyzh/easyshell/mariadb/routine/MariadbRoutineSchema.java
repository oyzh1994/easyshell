package cn.oyzh.easyshell.mariadb.routine;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.routine.DBRoutineSchema;
import cn.oyzh.fx.db.object.DBObject;

import java.util.List;

/**
 * MariaDB存储程序结构
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class MariadbRoutineSchema extends DBObject implements DBRoutineSchema, ObjectComparator<MariadbRoutineSchema> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.MARIADB;
    }

    /**
     * 参数列表
     */
    private List<MariadbRoutineParam> params;

    /**
     * 获取参数列表
     *
     * @return 参数列表
     */
    public List<MariadbRoutineParam> getParams() {
        return params;
    }

    /**
     * 设置参数列表
     *
     * @param params 参数列表
     */
    public void setParams(List<MariadbRoutineParam> params) {
        this.params = params;
    }

    @Override
    public void setCreateDefinition(String createDefinition) {
        DBRoutineSchema.super.setCreateDefinition(createDefinition);
        if (StringUtil.isNotBlank(createDefinition)) {
            String[] arr = createDefinition.split(" ");
            for (String string : arr) {
                if (StringUtil.startWithIgnoreCase(string, "DEFINER=")) {
                    this.setDefiner(string.substring(8));
                    break;
                }
            }
            String[] arr1 = createDefinition.split("COMMENT '");
            if (arr1.length >= 2) {
                this.setComment(arr1[1].substring(0, arr1[1].indexOf("'")));
            }
            String[] arr2 = createDefinition.split("COMMENT \"");
            if (arr2.length >= 2) {
                this.setComment(arr2[1].substring(0, arr2[1].indexOf("\"")));
            }
        }
    }

    @Override
    public boolean compare(MariadbRoutineSchema routine) {
        if (routine == null) {
            return false;
        }
        if (routine == this) {
            return true;
        }
        if (!StringUtil.equals(this.getDbName(), routine.getDbName())) {
            return false;
        }
        return StringUtil.equals(this.getName(), routine.getName());
    }
}
