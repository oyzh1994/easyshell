package cn.oyzh.easyshell.db.param;

import cn.oyzh.fx.db.DBName;

/**
 * 序列创建参数
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellSequenceCreateParam<T extends DBName> {

    /**
     * 库名称
     */
    private String dbName;

    /**
     * 模式名称
     */
    private String schema;

    /**
     * 序列
     */
    private T sequence;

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
     * 获取序列
     *
     * @return 序列
     */
    public T getSequence() {
        return this.sequence;
    }

    /**
     * 设置序列
     *
     * @param sequence 序列
     */
    public void setSequence(T sequence) {
        this.sequence = sequence;
    }

    /**
     * 获取序列名称
     *
     * @return 序列名称
     */
    public String getSequenceName() {
        return this.sequence.getName();
    }

    /**
     * 设置序列名称
     *
     * @param sequenceName 序列名称
     */
    public void setSequenceName(String sequenceName) {
        this.sequence.setName(sequenceName);
    }
}
