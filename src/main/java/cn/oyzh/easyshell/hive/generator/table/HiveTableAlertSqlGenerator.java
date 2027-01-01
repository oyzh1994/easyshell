package cn.oyzh.easyshell.hive.generator.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.hive.generator.HiveDdlUtil;
import cn.oyzh.easyshell.hive.object.HiveTable;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBTableAlertParam;

import java.util.List;

/**
 * Hive 修改表 SQL 生成器。
 * <p>
 * 新增列使用 {@code ADD COLUMNS}，改名/改类型/改注释使用 {@code CHANGE COLUMN}，
 * 删除列使用 {@code REPLACE COLUMNS} 完整重写列清单；表注释与表属性通过
 * {@code SET/UNSET TBLPROPERTIES} 更新；存储格式、存储位置与内外表类型不支持在线变更。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class HiveTableAlertSqlGenerator extends DBTableAlertSqlGenerator {

    /**
     * 构造 HiveTableAlertSqlGenerator 实例
     */
    public HiveTableAlertSqlGenerator() {
        super(DBDialect.HIVE);
    }

    @Override
    protected void generateInner(DBTableAlertParam<?> param) {
        HiveTable table = param.getTable() instanceof HiveTable hiveTable ? hiveTable : null;
        String originalName = table == null ? param.tableName()
                : StringUtil.blankToDefault(table.originalName(), param.tableName());
        String newName = StringUtil.blankToDefault(param.tableName(), table == null ? null : table.getName());
        String database = param.dbName();
        if (StringUtil.isBlank(database) && table != null) {
            database = table.getDbName();
        }
        List<? extends DBColumn> columns = param.getColumns();
        if ((columns == null || columns.isEmpty()) && table != null) {
            columns = table.getColumns();
        }
        HiveTable original = table == null ? null : originalOf(table);
        List<String> statements = HiveDdlUtil.alterTableStatements(database, originalName, newName,
                columns, table, original);
        StringBuilder builder = new StringBuilder();
        for (String statement : statements) {
            if (!builder.isEmpty()) {
                builder.append(";\n");
            }
            builder.append(statement);
        }
        if (!builder.isEmpty()) {
            builder.append(';');
        }
        this.sqlBuilder.append(builder);
    }

    /**
     * 从表对象的原始数据快照还原原始模型
     *
     * @param table 表对象
     * @return 原始模型
     */
    private static HiveTable originalOf(HiveTable table) {
        HiveTable original = new HiveTable();
        original.setName(StringUtil.blankToDefault(table.originalName(), table.getName()));
        original.setDbName(table.getDbName());
        original.setComment(table.originalComment());
        original.setExternal(Boolean.TRUE.equals(table.getOriginalData("external")));
        original.setStoredAs(table.getOriginalDataString("storedAs"));
        original.setLocation(table.getOriginalDataString("location"));
        original.setTblProperties(table.getOriginalDataString("tblProperties"));
        return original;
    }
}
