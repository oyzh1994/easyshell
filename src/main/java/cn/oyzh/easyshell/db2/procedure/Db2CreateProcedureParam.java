package cn.oyzh.easyshell.db2.procedure;

/**
 * Db2创建存储过程参数
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class Db2CreateProcedureParam {

    /**
     * 模式名称
     */
    private String schema;

    /**
     * 存储过程
     */
    private Db2Procedure procedure;

    /**
     * 获取模式名称
     *
     * @return 模式名称
     */
    public String getSchema() {
        return schema;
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
     * 获取存储过程
     *
     * @return 存储过程
     */
    public Db2Procedure getProcedure() {
        return procedure;
    }

    /**
     * 设置存储过程
     *
     * @param procedure 存储过程
     */
    public void setProcedure(Db2Procedure procedure) {
        this.procedure = procedure;
    }

    /**
     * 获取存储过程名称
     *
     * @return 存储过程名称
     */
    public String getProcedureName() {
        return this.procedure.getName();
    }

    /**
     * 设置存储过程名称
     *
     * @param functionName 存储过程名称
     */
    public void setProcedureName(String functionName) {
        this.procedure.setName(functionName);
    }
}
