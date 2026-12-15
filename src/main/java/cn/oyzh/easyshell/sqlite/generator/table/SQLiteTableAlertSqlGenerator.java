package cn.oyzh.easyshell.sqlite.generator.table;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.easyshell.sqlite.object.SQLiteIndex;
import cn.oyzh.easyshell.sqlite.object.SQLiteTrigger;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.sqlite.generator.SQLiteGeneratorUtil;
import cn.oyzh.fx.db.generator.DBSqlGenerator;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * SQLite修改表SQL生成器
 *
 * <p>SQLite 不支持 MySQL 式的字段修改语法，必要差异是采用临时表重建。</p>
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class SQLiteTableAlertSqlGenerator extends DBSqlGenerator {
    public SQLiteTableAlertSqlGenerator( ) {
        super(DBDialect.SQLITE);
    }


    /**
     * 生成SQL片段
     *
     * @param param 修改表参数
     */
    private void _generate(DBTableAlertParam<?> param) {
        String originalName = StringUtil.blankToDefault(
                param.getTable().originalName(), param.tableName());
        String tableName = param.tableName();
        String temporaryName = "__easyshell_new_" + UUID.randomUUID().toString().replace("-", "");
        StringBuilder script = new StringBuilder("BEGIN;\n");
        // 重建表定义必须排除被标记删除的列，否则删列后新表仍保留该列（只是数据不迁移）。
        List<DBColumn> retainedColumns = new ArrayList<>();
        for (DBColumn column : param.getColumns()) {
            if (!column.isDeleted()) {
                retainedColumns.add(column);
            }
        }
        script.append(SQLiteTableCreateSqlGenerator.createTable(temporaryName,
                retainedColumns, ((SQLiteTable) param.getTable()).getConstraints(),
                ((SQLiteTable) param.getTable()).isWithoutRowid(), ((SQLiteTable) param.getTable()).isStrict())).append('\n');
        List<String> copyTargetColumns = new ArrayList<>();
        List<String> copySourceColumns = new ArrayList<>();
        for (DBColumn column : param.getColumns()) {
            if (column.isCreated() || column.isDeleted() || column.isGenerated()) {
                continue;
            }
            String sourceName = StringUtil.blankToDefault(column.originalName(), column.getName());
            copyTargetColumns.add(SQLiteGeneratorUtil.quote(column.getName()));
            copySourceColumns.add(SQLiteGeneratorUtil.quote(sourceName));
        }
        if (!copyTargetColumns.isEmpty()) {
            script.append("INSERT INTO ").append(SQLiteGeneratorUtil.quote(temporaryName))
                    .append(" (").append(String.join(", ", copyTargetColumns)).append(")\nSELECT ")
                    .append(String.join(", ", copySourceColumns)).append(" FROM ")
                    .append(SQLiteGeneratorUtil.quote(originalName)).append(";\n");
        }
        script.append("DROP TABLE ").append(SQLiteGeneratorUtil.quote(originalName)).append(";\n");
        script.append("ALTER TABLE ").append(SQLiteGeneratorUtil.quote(temporaryName))
                .append(" RENAME TO ").append(SQLiteGeneratorUtil.quote(tableName)).append(";\n");
        if (param.getIndexes() != null) {
            for (DBIndex index : param.getIndexes()) {
                if (!index.isDeleted() && StringUtil.isNotBlank(index.getDefinition())) {
                    String definition = SQLiteGeneratorUtil.replaceTableReference(
                            ((SQLiteIndex) index).normalizedDefinition(originalName, tableName), originalName, tableName);
                    script.append(definition).append(";\n");
                }
            }
        }
        if (param.getTriggers() != null) {
            for (DBTrigger trigger : param.getTriggers()) {
                if (!trigger.isDeleted() && StringUtil.isNotBlank(trigger.getDefinition())) {
                    String definition = SQLiteGeneratorUtil.replaceTableReference(
                            ((SQLiteTrigger) trigger).normalizedDefinition(originalName, tableName), originalName, tableName);
                    script.append(definition).append(";\n");
                }
            }
        }
        script.append("COMMIT;");
        this.sqlBuilder.append(script);
    }

    /**
     * 生成SQL列表
     *
     * @param param 修改表参数
     * @return SQL列表
     */
    public List<String> generate(DBTableAlertParam<?> param) {
        this._generate(param);
        return this.buildSql();
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改表参数
     * @return SQL语句
     */
    public String generateSingle(DBTableAlertParam<?> param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成SQL列表
     *
     * @param param 修改表参数
     * @return SQL列表
     */
    public static List<String> generateSql(DBTableAlertParam<?> param) {
        return new SQLiteTableAlertSqlGenerator().generate(param);
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改表参数
     * @return SQL语句
     */
    public static String generateSqlSingle(DBTableAlertParam<?> param) {
        return new SQLiteTableAlertSqlGenerator().generateSingle(param);
    }
}
