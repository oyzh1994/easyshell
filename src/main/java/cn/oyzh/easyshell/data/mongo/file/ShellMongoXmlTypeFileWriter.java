package cn.oyzh.easyshell.data.mongo.file;

import cn.oyzh.common.file.LineFileWriter;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.easyshell.mongo.column.MongoColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.util.mongo.ShellMongoDataUtil;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Map;

/**
 * Mongo Xml类型文件写入器
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMongoXmlTypeFileWriter extends ShellMongoTypeFileWriter {

    /**
     * 字段列表
     */
    private DBColumns<MongoColumn> columns;

    /**
     * 导出配置
     */
    private DBDataExportConfig config;

    /**
     * 文件写入器
     */
    private LineFileWriter writer;

    /**
     * 构造 Mongo Xml类型文件写入器
     *
     * @param filePath 文件路径
     * @param config   导出配置
     * @param columns  字段列表
     * @throws FileNotFoundException 文件未找到异常
     */
    public ShellMongoXmlTypeFileWriter(String filePath, DBDataExportConfig config, DBColumns<MongoColumn> columns) throws FileNotFoundException {
        this.columns = columns;
        this.config = config;
        this.writer = LineFileWriter.create(filePath, config.getCharset());
    }

    @Override
    public void writeHeader() throws Exception {
        this.writer.writeLine("<?xml version=\"1.0\" standalone=\"yes\"?>");
        this.writer.writeLine("<RECORDS>");
    }

    @Override
    public void writeTrial() throws Exception {
        this.writer.writeLine("</RECORDS>");
    }

    @Override
    public void writeRecord(Map<String, Object> object) throws Exception {
        StringBuilder builder;
        if (this.config.isFieldToAttr()) {
            builder = new StringBuilder("  <RECORD ");
            for (MongoColumn column : this.columns) {
                if (!object.containsKey(column.getName())) {
                    continue;
                }
                // 值处理
                Object val = this.parameterized(column, object.get(column.getName()), this.config);
                if (val != null) {
                    builder.append(column.getName())
                            .append("=\"")
                            .append(val)
                            .append("\" ");
                }
            }
            builder.append(" />");
        } else {
            builder = new StringBuilder("  <RECORD>\n");
            for (MongoColumn column : this.columns) {
                if (!object.containsKey(column.getName())) {
                    continue;
                }
                // 名称
                builder.append("   <").append(column.getName());
                // 值处理
                Object val = this.parameterized(column, object.get(column.getName()), this.config);
                if (val != null) {
                    builder.append(">");
                    builder.append(val);
                    builder.append("</").append(column.getName()).append(">");
                } else {
                    builder.append("/>");
                }
                builder.append("\n");
            }
            builder.append("  </RECORD>");
        }
        this.writer.writeLine(builder.toString());
    }

    @Override
    public void close() throws IOException {
        if (this.writer != null) {
            IOUtil.close(this.writer);
            this.writer = null;
            this.config = null;
            this.columns = null;
        }
    }

    @Override
    public Object parameterized(MongoColumn column, Object value, DBDataExportConfig config) {
        if (value == null) {
            return null;
        }
        value = ShellMongoDataUtil.valueStandardization(value);
        Object data = super.parameterized(column, value, config);
        if (!this.config.isFieldToAttr()) {
            return data;
        }
        if (column.supportString() || column.supportJson() || column.supportJsonArray() || column.supportCode()) {
            return ShellMongoDataUtil.escapeQuotes((String) data);
        }
        return data;
    }
}
