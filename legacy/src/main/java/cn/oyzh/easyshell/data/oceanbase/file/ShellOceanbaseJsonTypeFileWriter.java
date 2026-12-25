//import cn.oyzh.fx.db.column.DBColumns;
//package cn.oyzh.easyshell.data.oceanbase.file;

//import cn.oyzh.common.file.LineFileWriter;
//import cn.oyzh.easyshell.oceanbase.object.OceanbaseColumn;
//import DBColumns<OceanbaseColumn>;
//import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
//import com.alibaba.fastjson2.JSON;

//import java.io.FileNotFoundException;
//import java.io.IOException;
//import java.util.Map;

///**
// * Oceanbase Json类型文件写入器
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellOceanbaseJsonTypeFileWriter extends ShellOceanbaseTypeFileWriter {

//    /**
//     * 字段列表
//     */
//    private DBColumns<OceanbaseColumn> columns;

//    /**
//     * 导出配置
//     */
//    private DBDataExportConfig config;

//    /**
//     * 文件读取器
//     */
//    private LineFileWriter writer;

//    /**
//     * 是否首次写入
//     */
//    private boolean firstWrite = true;

//    /**
//     * 构造 Oceanbase Json类型文件写入器
//     *
//     * @param filePath 文件路径
//     * @param config   导出配置
//     * @param columns  字段列表
//     * @throws FileNotFoundException 文件未找到异常
//     */
//    public ShellOceanbaseJsonTypeFileWriter(String filePath, DBDataExportConfig config, DBColumns<OceanbaseColumn> columns) throws FileNotFoundException {
//        this.columns = columns;
//        this.config = config;
//        this.writer = LineFileWriter.create(filePath, config.getCharset());
//    }

//    @Override
//    public void writeHeader() throws Exception {
//        if (this.config.isEarlyVersion()) {
//            this.writer.writeLine("{");
//            this.writer.writeLine(" \"RECORDS\": [");
//        } else {
//            this.writer.writeLine("[");
//        }
//    }

//    @Override
//    public void writeTrial() throws Exception {
//        if (this.config.isEarlyVersion()) {
//            this.writer.write("\n]}");
//        } else {
//            this.writer.write("\n]");
//        }
//    }

//    @Override
//    public void writeRecord(Map<String, Object> object) throws Exception {
//        if (!this.firstWrite) {
//            this.writer.write(",\n");
//        }
//        int size = object.size();
//        StringBuilder builder = new StringBuilder("  {\n");
//        for (Map.Entry<String, Object> entry : object.entrySet()) {
//            // 名称
//            builder.append("   \"").append(entry.getKey()).append("\" : ");
//            // 值处理
//            OceanbaseColumn column = this.columns.column(entry.getKey());
//            Object val = this.parameterized(column, entry.getValue(), this.config);
//            builder.append(JSON.toJSONString(val));
//            if (--size != 0) {
//                builder.append(",\n");
//            } else {
//                builder.append("\n");
//            }
//        }
//        builder.append("  }");
//        this.writer.write(builder.toString());
//        this.firstWrite = false;
//    }

//    @Override
//    public void close() throws IOException {
//        if (this.writer != null) {
//            this.writer.close();
//            this.writer = null;
//            this.config = null;
//            this.columns = null;
//        }
//    }

////    @Override
////    public Object parameterized(OceanbaseColumn column, Object value, DBDataExportConfig config) {
////        if (value == null) {
////            return null;
////        }
////        return super.parameterized(column, value, config);
////    }
//}
