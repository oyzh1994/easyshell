package cn.oyzh.easyshell.hsqldb.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.routine.DBRoutine;
import cn.oyzh.fx.db.object.DBNameObject;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Hsqldb 例程（函数或过程）。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class HsqldbRoutine extends DBObject implements DBFunction, DBProcedure, DBRoutine, DBNameObject, ObjectCopier<HsqldbRoutine> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.HSQLDB;
    }

    private String type;

    private String dataType;

    private String body;

    private String dataAccess;

    private boolean deterministic;

    /**
     * 获取类型
     *
     * @return 获取到的类型
     */
    public String getType() {
        return this.type;
    }

    /**
     * 设置类型
     *
     * @param type 类型
     */
    public void setType(String type) {
        this.type = type;
    }

    /**
     * 判断是否为Function
     *
     * @return 是否满足条件
     */
    public boolean isFunction() {
        return "FUNCTION".equalsIgnoreCase(this.type);
    }

    /**
     * 判断是否为Procedure
     *
     * @return 是否满足条件
     */
    public boolean isProcedure() {
        return "PROCEDURE".equalsIgnoreCase(this.type);
    }

    /**
     * 获取数据类型
     *
     * @return 获取到的数据类型
     */
    public String getDataType() {
        return this.dataType;
    }

    /**
     * 设置数据类型
     *
     * @param dataType 数据类型
     */
    public void setDataType(String dataType) {
        this.dataType = dataType;
    }

    /**
     * 获取内容
     *
     * @return 获取到的内容
     */
    public String getBody() {
        return this.body;
    }

    /**
     * 设置内容
     *
     * @param body 内容
     */
    public void setBody(String body) {
        this.body = body;
    }

    /**
     * 获取 SQL 数据访问特征
     *
     * @return 数据访问特征
     */
    public String getDataAccess() {
        return this.dataAccess;
    }

    /**
     * 设置 SQL 数据访问特征
     *
     * @param dataAccess 数据访问特征
     */
    public void setDataAccess(String dataAccess) {
        this.dataAccess = dataAccess;
    }

    /**
     * 判断是否为Deterministic
     *
     * @return 是否满足条件
     */
    public boolean isDeterministic() {
        return deterministic;
    }

    /**
     * 设置Deterministic
     *
     * @param deterministic 参数
     */
    public void setDeterministic(boolean deterministic) {
        this.deterministic = deterministic;
    }

    @Override
    public void copy(HsqldbRoutine routine) {
        if (routine == null) {
            return;
        }
        DBFunction.super.copyFunction(routine);
        this.type = routine.type;
        this.dataType = routine.dataType;
        this.body = routine.body;
        this.dataAccess = routine.dataAccess;
        this.deterministic = routine.deterministic;
    }
}
