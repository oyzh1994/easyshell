//import cn.oyzh.fx.db.column.DBColumns;
//package cn.oyzh.easyshell.data.greatsql.file;

//import cn.oyzh.common.file.LineFileWriter;
//import cn.oyzh.common.util.IOUtil;
//import cn.oyzh.easyshell.greatsql.object.GreatsqlColumn;
//import DBColumns<GreatsqlColumn>;
//import cn.oyzh.fx.db.data.dto.DBDataExportConfig;

//import java.io.FileNotFoundException;
//import java.io.IOException;
//import java.util.Map;

///**
// * Greatsql Xml类型文件写入器
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellGreatsqlXmlTypeFileWriter extends ShellGreatsqlTypeFileWriter {

//    /**
//     * 字段列表
//     */
//    private DBColumns<GreatsqlColumn> columns;

//    /**
//     * 导出配置
//     */
//    private DBDataExportConfig config;

//    /**
//     * 文件写入器
//     */
//    private LineFileWriter writer;

//    /**
//     * 构造 Greatsql Xml类型文件写入器
//     *
//     * @param filePath 文件路径
//     * @param config   导出配置
//     * @param columns  字段列表
//     * @throws FileNotFoundException 文件未找到异常
//     */
//    public ShellGreatsqlXmlTypeFileWriter(String filePath, DBDataExportConfig config, DBColumns<GreatsqlColumn> columns) throws FileNotFoundException {
//        this.columns = columns;
//        this.config = config;
//        this.writer = LineFileWriter.create(filePath, config.getCharset());
//    }

//    @Override
//    public void writeHeader() throws Exception {
//        this.writer.writeLine("<?xml version=\"1.0\" standalone=\"yes\"?>");
//        this.writer.writeLine("<RECORDS>");
//    }

//    @Override
//    public void writeTrial() throws Exception {
//        this.writer.writeLine("</RECORDS>");
//    }

//    @Override
//    public void writeRecord(Map<String, Object> object) throws Exception {
//        StringBuilder builder;
//        if (this.config.isFieldToAttr()) {
//            builder = new StringBuilder("  <RECORD ");
//            for (Map.Entry<String, Object> entry : object.entrySet()) {
//                // 值处理
//                GreatsqlColumn column = this.columns.column(entry.getKey());
//                Object val = this.parameterized(column, entry.getValue(), this.config);
//                if (val != null) {
//                    builder.append(entry.getKey())
//                            .append("=\"")
//                            .append(this.escapeXml(val))
//                            .append("\" ");
//                }
//            }
//            builder.append(" />");
//        } else {
//            builder = new StringBuilder("  <RECORD>\n");
//            for (Map.Entry<String, Object> entry : object.entrySet()) {
//                // 名称
//                builder.append("   <").append(entry.getKey());
//                // 值处理
//                GreatsqlColumn column = this.columns.column(entry.getKey());
//                Object val = this.parameterized(column, entry.getValue(), this.config);
//                if (val != null) {
//                    builder.append(">");
//                    builder.append(this.escapeXml(val));
//                    builder.append("</").append(entry.getKey()).append(">");
//                } else {
//                    builder.append("/>");
//                }
//                builder.append("\n");
//            }
//            builder.append("  </RECORD>");
//        }
//        this.writer.writeLine(builder.toString());
//    }

//    @Override
//    public void close() throws IOException {
//        if (this.writer != null) {
//            IOUtil.close(this.writer);
//            this.writer = null;
//            this.config = null;
//            this.columns = null;
//        }
//    }

////    @Override
////    public Object parameterized(GreatsqlColumn column, Object value, DBDataExportConfig config) {
////        if (value == null) {
////            return null;
////        }
////        return super.parameterized(column, value, config);
////    }
//}
