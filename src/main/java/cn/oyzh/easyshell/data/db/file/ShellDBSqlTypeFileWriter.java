package cn.oyzh.easyshell.data.db.file;

import cn.oyzh.common.file.LineFileWriter;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
import cn.oyzh.fx.db.util.DBUtil;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * 数据库 Sql类型文件写入器
 * <p>
 * 由各数据库专用写入器（ShellDamengSqlTypeFileWriter 等）合并而来，
 * 方言差异由 {@link ShellDBDataFormatter} 承载（复杂字面量、几何/年类型、
 * 自增插入开关、序列重置、整句构建钩子等）。
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBSqlTypeFileWriter extends ShellDBTypeFileWriter {

    /**
     * 文件写入器
     */
    private final LineFileWriter writer;

    /**
     * 表名称
     */
    private String table;

    /**
     * 构造 数据库Sql类型文件写入器
     *
     * @param filePath  文件路径
     * @param config    导出配置
     * @param columns   字段列表
     * @param formatter 方言格式化器
     * @throws FileNotFoundException 文件未找到异常
     */
    public ShellDBSqlTypeFileWriter(String filePath, DBDataExportConfig config, DBColumns<? extends DBColumn> columns, ShellDBDataFormatter formatter) throws FileNotFoundException {
        super(config, columns, formatter);
        this.writer = LineFileWriter.create(filePath, config.getCharset());
    }

    /**
     * 设置表名称
     *
     * @param table 表名称
     */
    public void setTable(String table) {
        this.table = table;
    }

    @Override
    public void writeHeader() throws Exception {
        for (String line : this.formatter.headerLines(this.columns, this.table)) {
            this.writer.writeLine(line);
        }
        super.writeHeader();
    }

    @Override
    public void writeTrial() throws Exception {
        for (String line : this.formatter.tailLines(this.columns, this.table)) {
            this.writer.writeLine(line);
        }
        super.writeTrial();
    }

    @Override
    public void writeRecord(Map<String, Object> object) throws Exception {
        // 方言自定义构建优先
        String sql = this.formatter.insertSql(this.columns, object, this.config.isIncludeTitle());
        if (sql == null) {
            sql = this.buildInsertSql(object);
        }
        this.writer.writeLine(sql);
    }

    /**
     * 构建记录的 INSERT 语句（通用模板）
     *
     * @param object 记录
     * @return INSERT 语句
     */
    private String buildInsertSql(Map<String, Object> object) {
        DBDialect dialect = this.formatter.getDialect();
        List<? extends DBColumn> columnList = this.columns.sortOfPosition();
        List<? extends DBColumn> writableColumns = columnList.stream()
                .filter(column -> !column.isGenerated())
                .toList();
        final String sqlBase = "INSERT INTO " + this.formatter.tableReference(this.columns);
        StringBuilder sql = new StringBuilder(sqlBase);
        if (this.config.isIncludeTitle()) {
            sql.append("(");
            for (DBColumn dbColumn : writableColumns) {
                sql.append(DBUtil.wrap(dbColumn.getName(), dialect)).append(", ");
            }
            if (sql.toString().endsWith(", ")) {
                sql.delete(sql.length() - 2, sql.length());
            }
            sql.append(")");
        }
        sql.append(" VALUES (");
        for (DBColumn dbColumn : writableColumns) {
            Object val = object.get(dbColumn.getName());
            val = this.parameterizedSql(dbColumn, val);
            sql.append(val).append(", ");
        }
        if (sql.toString().endsWith(", ")) {
            sql.delete(sql.length() - 2, sql.length());
        }
        sql.append(");");
        return sql.toString();
    }

    /**
     * 参数化（SQL模式）
     *
     * @param column 字段
     * @param value  值
     * @return SQL 字面量
     */
    private Object parameterizedSql(DBColumn column, Object value) {
        return this.formatter.parameterizedSql(column, value, this.config);
    }

    @Override
    public void close() throws IOException {
        if (this.writer != null) {
            this.writer.close();
            this.config = null;
            this.columns = null;
        }
    }
}
