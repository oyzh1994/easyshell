//import cn.oyzh.fx.db.column.DBColumns;
//package cn.oyzh.easyshell.data.db2.file;

//import cn.oyzh.common.file.LineFileWriter;
//import cn.oyzh.easyshell.db2.object.Db2Column;
//import DBColumns<Db2Column>;
//import cn.oyzh.easyshell.util.db2.ShellDb2InsertSqlBuilder;
//import cn.oyzh.easyshell.util.db2.ShellDb2ComplexValueUtil;
//import cn.oyzh.easyshell.util.db2.ShellDb2DataUtil;
//import cn.oyzh.fx.db.data.dto.DBDataExportConfig;

//import java.io.FileNotFoundException;
//import java.io.IOException;
//import java.util.Map;

///**
// * Db2 Sql类型文件写入器
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellDb2SqlTypeFileWriter extends ShellDb2TypeFileWriter {

//    /**
//     * 字段列表
//     */
//    private DBColumns<Db2Column> columns;

//    /**
//     * 导出配置
//     */
//    private DBDataExportConfig config;

//    /**
//     * 文件写入器
//     */
//    private final LineFileWriter writer;

//    /**
//     * 构造 Db2 Sql类型文件写入器
//     *
//     * @param filePath 文件路径
//     * @param config   导出配置
//     * @param columns  字段列表
//     * @throws FileNotFoundException 文件未找到异常
//     */
//    public ShellDb2SqlTypeFileWriter(String filePath, DBDataExportConfig config, DBColumns<Db2Column> columns) throws FileNotFoundException {
//        this.columns = columns;
//        this.config = config;
//        this.writer = LineFileWriter.create(filePath, config.getCharset());
//    }

//    /**
//     * 表名称
//     */
//    private String table;

//    public void setTable(String table) {
//        this.table = table;
//    }

//    @Override
//    public void writeHeader() throws Exception {
//        super.writeHeader();
//    }

//    @Override
//    public void writeTrial() throws Exception {
//        super.writeTrial();
//    }

//    @Override
//    public void writeRecord(Map<String, Object> object) throws Exception {
//        this.writer.writeLine(ShellDb2InsertSqlBuilder.build(this.columns, object, this.config.isIncludeTitle()));
//    }

//    @Override
//    public void close() throws IOException {
//        this.writer.close();
//        this.config = null;
//        this.columns = null;
//    }

//    @Override
//    public Object parameterized(Db2Column column, Object value, DBDataExportConfig config) {
//        if (value == null) {
//            return "NULL";
//        }
//        value = ShellDb2DataUtil.valueStandardization(value);
//        //        if (column.supportGeometry()) {
//        //            return "ST_GeomFromText('" + value + "')";
//        //        }
//        if (column.isObjectType() || column.isCollectionType()) {
//            return ShellDb2ComplexValueUtil.toSqlLiteral(column, value, false);
//        }
//        return ShellDb2DataUtil.parameterizedForSql(column, value);
//    }
//}
