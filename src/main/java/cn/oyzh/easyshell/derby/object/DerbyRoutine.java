package cn.oyzh.easyshell.derby.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.routine.DBRoutine;
import cn.oyzh.fx.db.object.DBNameObject;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Derby 例程（函数或过程）。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class DerbyRoutine extends DBObject implements DBFunction, DBProcedure, DBRoutine, DBNameObject, ObjectCopier<DerbyRoutine> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.DERBY;
    }

    private String type;

    private String dataType;

    private String body;

    private String definition;

    private String externalName;

    private boolean deterministic;

    /**
     * SQL 数据访问级别：NO SQL / CONTAINS SQL / READS SQL DATA / MODIFIES SQL DATA
     */
    private String sqlDataAccess;

    /**
     * 是否通过外部 Java 方法名定义例程（对应 CREATE ALIAS ... FOR）。
     * 该标志仅用于设计页回显，生成 SQL 仍由 externalName 决定。
     */
    private boolean externalMethodMode;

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
     * 获取Definition
     *
     * @return 获取到的Definition
     */
    public String getDefinition() {
        return this.definition;
    }

    /**
     * 设置Definition
     *
     * @param definition 参数
     */
    public void setDefinition(String definition) {
        this.definition = definition;
    }

    /**
     * 获取External名称
     *
     * @return 获取到的External名称
     */
    public String getExternalName() {
        return externalName;
    }

    /**
     * 设置External名称
     *
     * @param externalName external名称
     */
    public void setExternalName(String externalName) {
        this.externalName = externalName;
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

    /**
     * 获取 SQL 数据访问级别。
     *
     * @return SQL 数据访问级别
     */
    public String getSqlDataAccess() {
        return sqlDataAccess;
    }

    /**
     * 设置 SQL 数据访问级别。
     *
     * @param sqlDataAccess SQL 数据访问级别
     */
    public void setSqlDataAccess(String sqlDataAccess) {
        this.sqlDataAccess = sqlDataAccess;
    }

    /**
     * 判断是否使用外部 Java 方法名定义例程
     *
     * @return 是否满足条件
     */
    public boolean isExternalMethodMode() {
        return externalMethodMode;
    }

    /**
     * 设置是否使用外部 Java 方法名定义例程
     *
     * @param externalMethodMode 是否使用外部方法
     */
    public void setExternalMethodMode(boolean externalMethodMode) {
        this.externalMethodMode = externalMethodMode;
    }

    @Override
    public void copy(DerbyRoutine routine) {
        this.setSchema(routine.getSchema());
        this.setName(routine.getName());
        this.type = routine.type;
        this.dataType = routine.dataType;
        this.body = routine.body;
        this.definition = routine.definition;
        this.externalName = routine.externalName;
        this.deterministic = routine.deterministic;
        this.sqlDataAccess = routine.sqlDataAccess;
        this.externalMethodMode = routine.externalMethodMode;
    }

    ///**
    // * 复制
    // *
    // * @return 处理结果
    // */
    //public DerbyRoutine copy() {
    //    DerbyRoutine routine = new DerbyRoutine();
    //    routine.setType(this.type);
    //    routine.setBody(this.body);
    //    routine.setDataType(this.dataType);
    //    routine.setDefinition(this.definition);
    //    routine.setExternalName(this.externalName);
    //    routine.setDeterministic(this.deterministic);
    //    return routine;
    //}
}
