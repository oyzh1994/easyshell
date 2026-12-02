package cn.oyzh.easyshell.db.param;

import cn.oyzh.fx.db.DBName;

/**
 * 过程创建参数
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellProcedureCreateParam<T extends DBName> {

    /**
     * 库名称
     */
    private String dbName;

    /**
     * 模式名称
     */
    private String schema;

    /**
     * 过程
     */
    private T procedure;

    /**
     * 获取库名称
     *
     * @return 库名称
     */
    public String getDbName() {
        return this.dbName;
    }

    /**
     * 设置库名称
     *
     * @param dbName 库名称
     */
    public void setDbName(String dbName) {
        this.dbName = dbName;
    }

    /**
     * 获取模式名称
     *
     * @return 模式名称
     */
    public String getSchema() {
        return this.schema;
    }

    /**
     * 设置模式名称
     *
     * @param schema 模式名称
     */
    public void setSchema(String schema) {
        this.schema = schema;
    }

    /**
     * 获取过程
     *
     * @return 过程
     */
    public T getProcedure() {
        return this.procedure;
    }

    /**
     * 设置过程
     *
     * @param procedure 过程
     */
    public void setProcedure(T procedure) {
        this.procedure = procedure;
    }

    /**
     * 获取过程名称
     *
     * @return 过程名称
     */
    public String getProcedureName() {
        return this.procedure.getName();
    }

    /**
     * 设置过程名称
     *
     * @param procedureName 过程名称
     */
    public void setProcedureName(String procedureName) {
        this.procedure.setName(procedureName);
    }
}
