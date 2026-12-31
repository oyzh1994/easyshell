package cn.oyzh.easyshell.questdb.generator.table;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.questdb.generator.QuestdbDdlUtil;
import cn.oyzh.easyshell.questdb.object.QuestdbTable;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBTableCreateParam;

import java.util.List;

/**
 * QuestDB 创建表 SQL 生成器。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class QuestdbTableCreateSqlGenerator extends DBTableCreateSqlGenerator {

    /**
     * 构造 QuestdbTableCreateSqlGenerator 实例
     */
    public QuestdbTableCreateSqlGenerator() {
        super(DBDialect.QUESTDB);
    }

    @Override
    protected void generateInner(DBTableCreateParam<?> param) {
        QuestdbTable table = param.getTable() instanceof QuestdbTable questdbTable ? questdbTable : null;
        this.sqlBuilder.append(createTable(param.tableName(), param.getColumns(), table)).append(';');
    }

    /**
     * 生成建表 SQL（不含结尾分号，可直接执行）
     *
     * @param name    表名称
     * @param columns 字段集合
     * @param table   表（携带时序属性，可为空）
     * @return SQL
     */
    public static String createTable(String name, List<? extends DBColumn> columns, QuestdbTable table) {
        if (CollectionUtil.isEmpty(columns)) {
            throw new IllegalArgumentException("QuestDB table requires at least one column: " + name);
        }
        return QuestdbDdlUtil.createTableSql(name, columns, table);
    }

    /**
     * 生成建表 SQL（不含结尾分号，可直接执行）
     *
     * @param name    表名称
     * @param columns 字段集合
     * @return SQL
     */
    public static String createTable(String name, List<? extends DBColumn> columns) {
        return createTable(name, columns, null);
    }

    /**
     * 生成建表预览 SQL（必要信息为空时使用占位值）
     *
     * @param name    表名称
     * @param columns 字段集合
     * @param table   表（携带时序属性，可为空）
     * @return SQL
     */
    public static String createTablePreview(String name, List<? extends DBColumn> columns, QuestdbTable table) {
        String tableName = StringUtil.blankToDefault(name, "Unnamed_Table");
        if (CollectionUtil.isEmpty(columns)) {
            return "CREATE TABLE " + QuestdbDdlUtil.quote(tableName) + " (\n    \"id\" LONG\n);";
        }
        return createTable(tableName, columns, table) + ";";
    }
}
