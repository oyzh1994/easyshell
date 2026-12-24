package cn.oyzh.easyshell.opengauss.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.routine.DBRoutine;
import cn.oyzh.fx.db.object.DBObject;

/**
 * OpenGauss存储程序结构
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class OpenGaussRoutine extends DBObject implements DBRoutine, ObjectComparator<OpenGaussRoutine> {

    /**
     * 获取例程实现语言（如 plpgsql、sql）
     *
     * @return 实现语言
     */
    public String getLanguage() {
        return this.getDataString("language");
    }

    /**
     * 设置例程实现语言（如 plpgsql、sql）
     *
     * @param language 实现语言
     */
    public void setLanguage(String language) {
        this.putData("language", language);
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.OPENGAUSS;
    }

//    /**
//     * 参数列表
//     */
//    private List<OpenGaussRoutineParam> params;
//
//    /**
//     * 获取参数列表
//     *
//     * @return 参数列表
//     */
//    public List<OpenGaussRoutineParam> getParams() {
//        return params;
//    }
//
//    /**
//     * 设置参数列表
//     *
//     * @param params 参数列表
//     */
//    public void setParams(List<OpenGaussRoutineParam> params) {
//        this.params = params;
//    }

    @Override
    public boolean compare(OpenGaussRoutine routine) {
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
