import cn.oyzh.fx.db.column.DBColumns;
//package cn.oyzh.easyshell.data.tdsql.file;

//import cn.oyzh.easyshell.tdsql.object.TdsqlColumn;
//import DBColumns<TdsqlColumn>;
//import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
//import cn.oyzh.store.file.CsvFileWriter;

//import java.io.IOException;
//import java.util.Map;

///**
// * Tdsql CSV类型文件写入器
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTdsqlCsvTypeFileWriter extends ShellTdsqlTypeFileWriter {

//    /**
//     * 字段列表
//     */
//    private DBColumns<TdsqlColumn> columns;

//    /**
//     * 导出配置
//     */
//    private DBDataExportConfig config;

//    /**
//     * CSV 写入器
//     */
//    private final CsvFileWriter writer;

//    /**
//     * 构造 Tdsql CSV类型文件写入器
//     *
//     * @param filePath 文件路径
//     * @param config   导出配置
//     * @param columns  字段列表
//     * @throws IOException IO 异常
//     */
//    public ShellTdsqlCsvTypeFileWriter(String filePath, DBDataExportConfig config, DBColumns<TdsqlColumn> columns) throws IOException {
//        this.columns = columns;
//        this.config = config;
//        this.writer = new CsvFileWriter(filePath, config, config.getFieldSeparator());
//    }

//    @Override
//    public void writeHeader() throws Exception {
//        this.writer.write(this.columns.columnNames());
//    }

//    @Override
//    public void writeRecord(Map<String, Object> object) throws Exception {
//        Object[] values = new Object[this.columns.size()];
//        for (Map.Entry<String, Object> entry : object.entrySet()) {
//            int index = this.columns.index(entry.getKey());
//            TdsqlColumn column = this.columns.column(entry.getKey());
//            Object val = this.parameterized(column, entry.getValue(), this.config);
//            values[index] = val;
//        }
//        this.writer.write(values);
//    }

//    @Override
//    public void close() throws IOException {
//        if (this.writer != null) {
//            this.writer.close();
//            this.config = null;
//            this.columns = null;
//        }
//    }
//}
