//import cn.oyzh.fx.db.column.DBColumns;
//package cn.oyzh.easyshell.data.mariadb.file;

//import cn.oyzh.easyshell.mariadb.object.MariadbColumn;
//import DBColumns<MariadbColumn>;
//import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
//import cn.oyzh.store.file.CsvFileWriter;

//import java.io.IOException;
//import java.util.Map;

///**
// * Mariadb Txt类型文件写入器
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellMariadbTxtTypeFileWriter extends ShellMariadbTypeFileWriter {

//    /**
//     * 字段列表
//     */
//    private DBColumns<MariadbColumn> columns;

//    /**
//     * 导出配置
//     */
//    private DBDataExportConfig config;

//    /**
//     * 文件写入器
//     */
//    private CsvFileWriter writer;

//    /**
//     * 构造 Mariadb Txt类型文件写入器
//     *
//     * @param filePath 文件路径
//     * @param config   导出配置
//     * @param columns  字段列表
//     * @throws IOException IO 异常
//     */
//    public ShellMariadbTxtTypeFileWriter(String filePath, DBDataExportConfig config, DBColumns<MariadbColumn> columns) throws IOException {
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
//            MariadbColumn column = this.columns.column(entry.getKey());
//            Object val = this.parameterized(column, entry.getValue(), this.config);
//            values[index] = val;
//        }
//        this.writer.write(values);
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
//}
