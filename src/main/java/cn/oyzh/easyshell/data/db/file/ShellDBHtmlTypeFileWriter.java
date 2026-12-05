package cn.oyzh.easyshell.data.db.file;

import cn.oyzh.common.file.LineFileWriter;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * 数据库 Html类型文件写入器
 * <p>
 * 由各数据库专用写入器（ShellDamengHtmlTypeFileWriter 等）合并而来。
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDBHtmlTypeFileWriter extends ShellDBTypeFileWriter {

    /**
     * 文件写入器
     */
    private LineFileWriter writer;

    /**
     * 构造 数据库Html类型文件写入器
     *
     * @param filePath  文件路径
     * @param config    导出配置
     * @param columns   字段列表
     * @param formatter 方言格式化器
     * @throws FileNotFoundException 文件未找到异常
     */
    public ShellDBHtmlTypeFileWriter(String filePath, DBDataExportConfig config, DBColumns<? extends DBColumn> columns, ShellDBDataFormatter formatter) throws FileNotFoundException {
        super(config, columns, formatter);
        this.writer = LineFileWriter.create(filePath, config.getCharset());
    }

    @Override
    public void writeHeader() throws Exception {
        String head = """
                <!DOCTYPE html>
                <html>
                <head>
                <meta charset="UTF-8">
                <style>
                table{
                border-collapse: collapse;
                width: 100%;
                }
                th, td{
                text-align: left;
                padding: 8px;
                }
                tr:nth-child(even){
                background-color: #fafafa;
                }
                th{
                background-color: #7799AA;
                color: white;
                }
                </style>
                </head>
                <body>
                <table>
                """;
        List<? extends DBColumn> columnList = columns.sortOfPosition();
        StringBuilder builder = new StringBuilder(head);
        builder.append("\n<tr>");
        for (DBColumn dbColumn : columnList) {
            builder.append("<th>").append(dbColumn.getName()).append("</th>");
        }
        builder.append("</tr>");
        this.writer.writeLine(builder.toString());
    }

    @Override
    public void writeTrial() throws Exception {
        String tail = """
                </table>
                </body>
                </html>
                """;
        this.writer.writeLine(tail);
    }

    @Override
    public void writeRecord(Map<String, Object> object) throws Exception {
        StringBuilder builder = new StringBuilder("<tr>");
        Object[] values = new Object[this.columns.size()];
        for (Map.Entry<String, Object> entry : object.entrySet()) {
            int index = this.columns.index(entry.getKey());
            DBColumn column = this.columns.column(entry.getKey());
            Object val = this.parameterized(column, entry.getValue());
            values[index] = this.formatter.delimitValue(val);
        }
        for (Object val : values) {
            builder.append("<td>").append(this.formatter.escapeXml(val)).append("</td>");
        }
        builder.append("</tr>");
        this.writer.writeLine(builder.toString());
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
