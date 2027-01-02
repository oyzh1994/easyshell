package cn.oyzh.easyshell.trino.generator.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.trino.ShellTrinoHelper;
import cn.oyzh.easyshell.trino.generator.TrinoDdlUtil;
import cn.oyzh.easyshell.trino.object.TrinoTable;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBTableCreateParam;

import java.util.List;

/**
 * Trino 创建表 SQL 生成器。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class TrinoTableCreateSqlGenerator extends DBTableCreateSqlGenerator {

    /**
     * 构造 TrinoTableCreateSqlGenerator 实例
     */
    public TrinoTableCreateSqlGenerator() {
        super(DBDialect.TRINO);
    }

    @Override
    protected void generateInner(DBTableCreateParam<?> param) {
        TrinoTable table = param.getTable() instanceof TrinoTable trinoTable ? trinoTable : null;
        String inputDb = StringUtil.blankToDefault(param.getDbName(),
                StringUtil.blankToDefault(param.dbName(), table == null ? null : table.getDbName()));
        String catalog = StringUtil.blankToDefault(ShellTrinoHelper.catalogOf(inputDb), inputDb);
        String schema = StringUtil.blankToDefault(param.getSchema(),
                StringUtil.blankToDefault(table == null ? null : table.getSchema(), ShellTrinoHelper.schemaOf(inputDb)));
        this.sqlBuilder.append(createTable(catalog, schema, param.tableName(), param.getColumns(), table));
    }

    /**
     * 生成建表 SQL（含结尾分号）
     *
     * @param catalog catalog
     * @param schema  模式
     * @param name    表名
     * @param columns 字段集合
     * @param table   表模型（可为空）
     * @return SQL
     */
    public static String createTable(String catalog, String schema, String name,
                                     List<? extends DBColumn> columns, TrinoTable table) {
        return TrinoDdlUtil.stripSemicolon(TrinoDdlUtil.createTableSql(catalog, schema, name, table, columns)) + ";";
    }

    /**
     * 生成建表 SQL（兼容仅传 catalog 或 catalog/schema 的调用）
     *
     * @param database catalog 或 catalog/schema
     * @param name     表名
     * @param columns  字段集合
     * @param table    表模型（可为空）
     * @return SQL
     */
    public static String createTable(String database, String name, List<? extends DBColumn> columns, TrinoTable table) {
        String catalog = StringUtil.blankToDefault(ShellTrinoHelper.catalogOf(database), database);
        String schema = StringUtil.blankToDefault(ShellTrinoHelper.schemaOf(database), table == null ? null : table.getSchema());
        return createTable(catalog, schema, name, columns, table);
    }

    /**
     * 生成建表 SQL（含结尾分号）
     *
     * @param name    表名
     * @param columns 字段集合
     * @return SQL
     */
    public static String createTable(String name, List<? extends DBColumn> columns) {
        return createTable((String) null, (String) null, name, columns, null);
    }

    /**
     * 生成建表预览 SQL，必要信息为空时使用占位值
     *
     * @param catalog catalog
     * @param schema  模式
     * @param name    表名
     * @param columns 字段集合
     * @param table   表模型（可为空）
     * @return SQL
     */
    public static String createTablePreview(String catalog, String schema, String name,
                                            List<? extends DBColumn> columns, TrinoTable table) {
        String tableName = StringUtil.blankToDefault(name, "Unnamed_Table");
        if (columns == null || columns.isEmpty()) {
            return "CREATE TABLE " + TrinoDdlUtil.qualify(catalog, schema, tableName) + " (\n    \"id\" INTEGER\n);";
        }
        return createTable(catalog, schema, tableName, columns, table);
    }

    /**
     * 生成建表预览 SQL（兼容旧签名）
     *
     * @param database catalog 或 catalog/schema
     * @param name     表名
     * @param columns  字段集合
     * @param table    表模型（可为空）
     * @return SQL
     */
    public static String createTablePreview(String database, String name, List<? extends DBColumn> columns, TrinoTable table) {
        String tableName = StringUtil.blankToDefault(name, "Unnamed_Table");
        if (columns == null || columns.isEmpty()) {
            String catalog = StringUtil.blankToDefault(ShellTrinoHelper.catalogOf(database), database);
            String schema = StringUtil.blankToDefault(ShellTrinoHelper.schemaOf(database), table == null ? null : table.getSchema());
            return "CREATE TABLE " + TrinoDdlUtil.qualify(catalog, schema, tableName) + " (\n    \"id\" INTEGER\n);";
        }
        return createTable(database, tableName, columns, table);
    }
}
