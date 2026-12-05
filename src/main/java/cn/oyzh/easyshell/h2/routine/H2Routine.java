package cn.oyzh.easyshell.h2.routine;

import cn.oyzh.fx.db.DBFunction;
import cn.oyzh.fx.db.DBProcedure;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBName;

/**
 * H2 例程（函数或过程）。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class H2Routine implements DBFunction, DBProcedure, DBName, ObjectCopier<H2Routine> {

    private String schema;

    private String name;

    private String type;

    private String dataType;

    private String body;

    private String definition;

    private String externalName;

    private boolean deterministic;

    /**
     * 获取Schema
     *
     * @return 获取到的Schema
     */
    public String getSchema() {
        return this.schema;
    }

    /**
     * 设置Schema
     *
     * @param schema 参数
     */
    public void setSchema(String schema) {
        this.schema = schema;
    }

    /**
     * 获取名称
     *
     * @return 获取到的名称
     */
    public String getName() {
        return this.name;
    }

    /**
     * 设置名称
     *
     * @param name 名称
     */
    public void setName(String name) {
        this.name = name;
    }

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

    @Override
    public void copy(H2Routine routine) {
        this.schema = routine.schema;
        this.name = routine.name;
        this.type = routine.type;
        this.dataType = routine.dataType;
        this.body = routine.body;
        this.definition = routine.definition;
        this.externalName = routine.externalName;
        this.deterministic = routine.deterministic;
    }

    /**
     * 复制
     *
     * @return 处理结果
     */
    public H2Routine copy() {
        H2Routine routine = new H2Routine();
        routine.setSchema(this.schema);
        routine.setName(this.name);
        routine.setType(this.type);
        routine.setDataType(this.dataType);
        routine.setBody(this.body);
        routine.setDefinition(this.definition);
        routine.setExternalName(this.externalName);
        routine.setDeterministic(this.deterministic);
        return routine;
    }
}
