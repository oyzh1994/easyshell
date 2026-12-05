package cn.oyzh.easyshell.data.db.file;

import cn.oyzh.common.file.LineFileWriter;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Map;

/**
 * 数据库 Json类型文件写入器
 * <p>
 * 由各数据库专用写入器（ShellDamengJsonTypeFileWriter 等）合并而来，
 * 值序列化差异由 {@link ShellDBDataFormatter#jsonValue} 承载。
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDBJsonTypeFileWriter extends ShellDBTypeFileWriter {

    /**
     * 文件读取器
     */
    private LineFileWriter writer;

    /**
     * 是否首次写入
     */
    private boolean firstWrite = true;

    /**
     * 构造 数据库Json类型文件写入器
     *
     * @param filePath  文件路径
     * @param config    导出配置
     * @param columns   字段列表
     * @param formatter 方言格式化器
     * @throws FileNotFoundException 文件未找到异常
     */
    public ShellDBJsonTypeFileWriter(String filePath, DBDataExportConfig config, DBColumns<? extends DBColumn> columns, ShellDBDataFormatter formatter) throws FileNotFoundException {
        super(config, columns, formatter);
        this.writer = LineFileWriter.create(filePath, config.getCharset());
    }

    @Override
    public void writeHeader() throws Exception {
        if (this.config.isEarlyVersion()) {
            this.writer.writeLine("{");
            this.writer.writeLine(" \"RECORDS\": [");
        } else {
            this.writer.writeLine("[");
        }
    }

    @Override
    public void writeTrial() throws Exception {
        if (this.config.isEarlyVersion()) {
            this.writer.write("\n]}");
        } else {
            this.writer.write("\n]");
        }
    }

    @Override
    public void writeRecord(Map<String, Object> object) throws Exception {
        if (!this.firstWrite) {
            this.writer.write(",\n");
        }
        int size = object.size();
        StringBuilder builder = new StringBuilder("  {\n");
        for (Map.Entry<String, Object> entry : object.entrySet()) {
            // 名称
            builder.append("   \"").append(entry.getKey()).append("\" : ");
            // 值处理
            DBColumn column = this.columns.column(entry.getKey());
            Object val = this.formatter.jsonRawValue(column, entry.getValue(), this.config);
            builder.append(this.formatter.jsonValue(column, val, this.config));
            if (--size != 0) {
                builder.append(",\n");
            } else {
                builder.append("\n");
            }
        }
        builder.append("  }");
        this.writer.write(builder.toString());
        this.firstWrite = false;
    }

    @Override
    public void close() throws IOException {
        if (this.writer != null) {
            this.writer.close();
            this.writer = null;
            this.config = null;
            this.columns = null;
        }
    }
}
