package cn.oyzh.easyshell.data.db.file;

import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
import cn.oyzh.store.file.CsvFileWriter;

import java.io.IOException;
import java.util.Map;

/**
 * 数据库 Txt类型文件写入器
 * <p>
 * 由各数据库专用写入器（ShellDamengTxtTypeFileWriter 等）合并而来。
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBTxtTypeFileWriter extends ShellDBTypeFileWriter {

    /**
     * 文件写入器
     */
    private CsvFileWriter writer;

    /**
     * 构造 数据库Txt类型文件写入器
     *
     * @param filePath  文件路径
     * @param config    导出配置
     * @param columns   字段列表
     * @param formatter 方言格式化器
     * @throws IOException IO异常
     */
    public ShellDBTxtTypeFileWriter(String filePath, DBDataExportConfig config, DBColumns<? extends DBColumn> columns, ShellDBDataFormatter formatter) throws IOException {
        super(config, columns, formatter);
        this.writer = new CsvFileWriter(filePath, config, config.getFieldSeparator());
    }

    @Override
    public void writeHeader() throws Exception {
        this.writer.write(this.columns.columnNames());
    }

    @Override
    public void writeRecord(Map<String, Object> object) throws Exception {
        Object[] values = new Object[this.columns.size()];
        for (Map.Entry<String, Object> entry : object.entrySet()) {
            int index = this.columns.index(entry.getKey());
            DBColumn column = this.columns.column(entry.getKey());
            Object val = this.parameterized(column, entry.getValue());
            values[index] = this.formatter.delimitValue(val);
        }
        this.writer.write(values);
    }

    @Override
    public void close() throws IOException {
        if (this.writer != null) {
            this.writer.close();
            this.writer = null;
        }
        this.config = null;
        this.columns = null;
    }
}
