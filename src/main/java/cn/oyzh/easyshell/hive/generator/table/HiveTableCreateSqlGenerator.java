package cn.oyzh.easyshell.hive.generator.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.hive.generator.HiveDdlUtil;
import cn.oyzh.easyshell.hive.object.HiveTable;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBTableCreateParam;

import java.util.List;

/**
 * Hive 创建表 SQL 生成器。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class HiveTableCreateSqlGenerator extends DBTableCreateSqlGenerator {

    /**
     * 构造 HiveTableCreateSqlGenerator 实例
     */
    public HiveTableCreateSqlGenerator() {
        super(DBDialect.HIVE);
    }

    @Override
    protected void generateInner(DBTableCreateParam<?> param) {
        HiveTable table = param.getTable() instanceof HiveTable hiveTable ? hiveTable : null;
        String database = param.dbName();
        if (StringUtil.isBlank(database) && table != null) {
            database = table.getDbName();
        }
        this.sqlBuilder.append(createTable(database, param.tableName(), param.getColumns(), table)).append(';');
    }

    /**
     * 生成建表 SQL（含结尾分号）
     *
     * @param database 数据库
     * @param name     表名
     * @param columns  字段集合
     * @param table    表模型（可为空）
     * @return SQL
     */
    public static String createTable(String database, String name, List<? extends DBColumn> columns, HiveTable table) {
        return HiveDdlUtil.createTableSql(database, name, columns, table) + ";";
    }

    /**
     * 生成建表 SQL（含结尾分号）
     *
     * @param name    表名
     * @param columns 字段集合
     * @return SQL
     */
    public static String createTable(String name, List<? extends DBColumn> columns) {
        return createTable(null, name, columns, null);
    }

    /**
     * 生成建表预览 SQL，必要信息为空时使用占位值
     *
     * @param database 数据库
     * @param name     表名
     * @param columns  字段集合
     * @param table    表模型（可为空）
     * @return SQL
     */
    public static String createTablePreview(String database, String name, List<? extends DBColumn> columns, HiveTable table) {
        String tableName = StringUtil.blankToDefault(name, "Unnamed_Table");
        if (columns == null || columns.isEmpty()) {
            return "CREATE TABLE " + HiveDdlUtil.qualify(database, tableName) + " (\n    `id` INT\n);";
        }
        return createTable(database, tableName, columns, table);
    }
}
