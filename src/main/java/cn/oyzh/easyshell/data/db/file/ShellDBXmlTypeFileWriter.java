package cn.oyzh.easyshell.data.db.file;

import cn.oyzh.common.file.LineFileWriter;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Map;

/**
 * 数据库 Xml类型文件写入器
 * <p>
 * 由各数据库专用写入器（ShellDamengXmlTypeFileWriter 等）合并而来，
 * 方言值处理差异由 {@link ShellDBDataFormatter#xmlValue} 承载。
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBXmlTypeFileWriter extends ShellDBTypeFileWriter {

    /**
     * 文件写入器
     */
    private LineFileWriter writer;

    /**
     * 构造 数据库Xml类型文件写入器
     *
     * @param filePath  文件路径
     * @param config    导出配置
     * @param columns   字段列表
     * @param formatter 方言格式化器
     * @throws FileNotFoundException 文件未找到异常
     */
    public ShellDBXmlTypeFileWriter(String filePath, DBDataExportConfig config, DBColumns<? extends DBColumn> columns, ShellDBDataFormatter formatter) throws FileNotFoundException {
        super(config, columns, formatter);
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
            for (Map.Entry<String, Object> entry : object.entrySet()) {
                // 值处理
                DBColumn column = this.columns.column(entry.getKey());
                Object val = this.formatter.xmlValue(column, entry.getValue(), this.config);
                if (val != null) {
                    builder.append(entry.getKey())
                            .append("=\"")
                            .append(this.formatter.escapeXml(val))
                            .append("\" ");
                }
            }
            builder.append(" />");
        } else {
            builder = new StringBuilder("  <RECORD>\n");
            for (Map.Entry<String, Object> entry : object.entrySet()) {
                // 名称
                builder.append("   <").append(entry.getKey());
                // 值处理
                DBColumn column = this.columns.column(entry.getKey());
                Object val = this.formatter.xmlValue(column, entry.getValue(), this.config);
                if (val != null) {
                    builder.append(">");
                    builder.append(this.formatter.escapeXml(val));
                    builder.append("</").append(entry.getKey()).append(">");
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
}
