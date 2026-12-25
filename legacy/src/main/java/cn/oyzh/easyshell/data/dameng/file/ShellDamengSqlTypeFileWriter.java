//import cn.oyzh.fx.db.column.DBColumns;
//package cn.oyzh.easyshell.data.dameng.file;

//import cn.oyzh.common.date.DateUtil;
//import cn.oyzh.common.file.LineFileWriter;
//import cn.oyzh.common.util.HexUtil;
//import cn.oyzh.common.util.TextUtil;
//import cn.oyzh.easyshell.dameng.object.DamengColumn;
//import DBColumns<DamengColumn>;
//import cn.oyzh.easyshell.util.dameng.ShellDamengDataUtil;
//import cn.oyzh.fx.db.DBDialect;
//import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
//import cn.oyzh.fx.db.util.DBUtil;

//import java.io.FileNotFoundException;
//import java.io.IOException;
//import java.time.LocalDateTime;
//import java.util.Date;
//import java.util.List;
//import java.util.Map;

///**
// * Dameng Sql类型文件写入器
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellDamengSqlTypeFileWriter extends ShellDamengTypeFileWriter {

//    /**
//     * 字段列表
//     */
//    private DBColumns<DamengColumn> columns;

//    /**
//     * 导出配置
//     */
//    private DBDataExportConfig config;

//    /**
//     * 文件写入器
//     */
//    private final LineFileWriter writer;

//    /**
//     * 构造 Dameng Sql类型文件写入器
//     *
//     * @param filePath 文件路径
//     * @param config   导出配置
//     * @param columns  字段列表
//     * @throws FileNotFoundException 文件未找到异常
//     */
//    public ShellDamengSqlTypeFileWriter(String filePath, DBDataExportConfig config, DBColumns<DamengColumn> columns) throws FileNotFoundException {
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
//        if (this.table != null && this.columns.isIdentityAutoIncrementType()) {
//            String line = "SET IDENTITY_INSERT " + DBUtil.wrap(this.table, DBDialect.DAMENG) + " ON;";
//            this.writer.writeLine(line);
//        }
//        super.writeHeader();
//    }

//    @Override
//    public void writeTrial() throws Exception {
//        if (this.table != null && this.columns.isIdentityAutoIncrementType()) {
//            String line = "SET IDENTITY_INSERT " + DBUtil.wrap(this.table, DBDialect.DAMENG) + " OFF;";
//            this.writer.writeLine(line);
//        }
//        super.writeTrial();
//    }

//    @Override
//    public void writeRecord(Map<String, Object> object) throws Exception {
//        String tableName = this.columns.tableName();
//        List<DamengColumn> columnList = this.columns.sortOfPosition();
//        List<DamengColumn> writableColumns = columnList.stream()
//                .filter(column -> !column.isGenerated())
//                .toList();
//        final String sqlBase = "INSERT INTO " + DBUtil.wrap(tableName, DBDialect.DAMENG);
//        StringBuilder sql = new StringBuilder(sqlBase);
//        if (this.config.isIncludeTitle()) {
//            sql.append("(");
//            for (DamengColumn dbColumn : writableColumns) {
//                sql.append(DBUtil.wrap(dbColumn.getName(), DBDialect.DAMENG)).append(", ");
//            }
//            if (sql.toString().endsWith(", ")) {
//                sql.delete(sql.length() - 2, sql.length());
//            }
//            sql.append(")");
//        }
//        sql.append(" VALUES (");
//        for (DamengColumn dbColumn : writableColumns) {
//            Object val = object.get(dbColumn.getName());
//            val = this.parameterized(dbColumn, val, this.config);
//            sql.append(val).append(", ");
//        }
//        if (sql.toString().endsWith(", ")) {
//            sql.delete(sql.length() - 2, sql.length());
//        }
//        sql.append(");");
//        this.writer.writeLine(sql.toString());
//    }

//    @Override
//    public void close() throws IOException {
//        this.writer.close();
//        this.config = null;
//        this.columns = null;
//    }

//    @Override
//    public Object parameterized(DamengColumn column, Object value, DBDataExportConfig config) {
//        if (value == null) {
//            return "NULL";
//        }
//        String complexLiteral = ShellDamengDataUtil.complexLiteral(column, value);
//        if (complexLiteral != null) {
//            return complexLiteral;
//        }
//        value = ShellDamengDataUtil.valueStandardization(column, value);
//        //        if (column.supportGeometry()) {
//        //            return "ST_GeomFromText('" + value + "')";
//        //        }
//        if (column.isDateType() || column.supportTimestamp()) {
//            if (value instanceof LocalDateTime date) {
//                return "'" + DateUtil.format(date, config.getDateFormat()) + "'";
//            }
//            if (value instanceof Date date) {
//                return "'" + DateUtil.format(date, config.getDateFormat()) + "'";
//            }
//        }
//        //        if (column.supportJson()) {
//        //            return "'" + value + "'";
//        //        }
//        if (column.supportBinary()) {
//            byte[] bytes = (byte[]) value;
//            if (bytes.length == 0) {
//                return "NULL";
//            }
//            return "0x" + HexUtil.encodeHexStr(bytes, false);
//        }
//        if (column.supportBoolean()) {
//            if (value instanceof Boolean b) {
//                return b ? "1" : "0";
//            }
//        }
//        if (column.supportBit()) {
//            byte[] bytes = (byte[]) value;
//            if (bytes.length == 0) {
//                return "NULL";
//            }
//            return "b'" + TextUtil.byteToBitStr(bytes) + "'";
//        }
//        //        if (column.supportEnum()) {
//        //            return "'" + value + "'";
//        //        }
//        //        if (column.supportString()) {
//        //            value = DBDataUtil.escapeQuotes((String) value, DBDialect.DAMENG);
//        //            return "'" + str + "'";
//        //        }
//        return DBUtil.wrapData(value, DBDialect.DAMENG);
//    }
//}
