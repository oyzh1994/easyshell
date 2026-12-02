package cn.oyzh.easyshell.data.db.file;

import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
import cn.oyzh.fx.db.data.file.DBDataTypeFileWriter;

/**
 * 数据库类型文件写入器
 * <p>
 * 由各数据库专用写入器（ShellDamengCsvTypeFileWriter 等）合并而来的通用基类，
 * 方言差异由 {@link ShellDBDataFormatter} 承载。
 *
 * @author oyzh
 * @since 2026-12-03
 */
public abstract class ShellDBTypeFileWriter extends DBDataTypeFileWriter {

    /**
     * 字段列表
     */
    protected DBColumns<? extends DBColumn> columns;

    /**
     * 导出配置
     */
    protected DBDataExportConfig config;

    /**
     * 方言格式化器
     */
    protected final ShellDBDataFormatter formatter;

    /**
     * 构造 数据库类型文件写入器
     *
     * @param config    导出配置
     * @param columns   字段列表
     * @param formatter 方言格式化器
     */
    protected ShellDBTypeFileWriter(DBDataExportConfig config, DBColumns<? extends DBColumn> columns, ShellDBDataFormatter formatter) {
        this.columns = columns;
        this.config = config;
        this.formatter = formatter;
    }

    /**
     * 参数化
     *
     * @param column 字段
     * @param value  值
     * @return 参数化后的值
     */
    protected Object parameterized(DBColumn column, Object value) {
        return this.formatter.parameterized(column, value, this.config);
    }
}
