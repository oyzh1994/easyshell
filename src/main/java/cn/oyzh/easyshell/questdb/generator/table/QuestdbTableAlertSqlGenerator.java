package cn.oyzh.easyshell.questdb.generator.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.questdb.generator.QuestdbDdlUtil;
import cn.oyzh.easyshell.questdb.object.QuestdbTable;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBTableAlertParam;

import java.util.List;

/**
 * QuestDB 修改表 SQL 生成器。
 * <p>
 * QuestDB 支持 {@code ALTER TABLE} 增删列、重命名列、改列类型与切换 SYMBOL 索引，
 * 支持 {@code SET TYPE WAL/BYPASS WAL} 切换 WAL 与 {@code RENAME TABLE} 重命名；
 * 指定时间戳列与分区方式属于建表期属性，不支持在线变更。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class QuestdbTableAlertSqlGenerator extends DBTableAlertSqlGenerator {

    /**
     * 构造 QuestdbTableAlertSqlGenerator 实例
     */
    public QuestdbTableAlertSqlGenerator() {
        super(DBDialect.QUESTDB);
    }

    @Override
    protected void generateInner(DBTableAlertParam<?> param) {
        String originalName = StringUtil.blankToDefault(param.getTable().originalName(), param.tableName());
        String tableName = StringUtil.blankToDefault(param.tableName(), param.getTable().getName());
        QuestdbTable table = param.getTable() instanceof QuestdbTable questdbTable ? questdbTable : null;
        List<? extends DBColumn> columns = param.getColumns();
        List<String> statements = QuestdbDdlUtil.alterTableStatements(originalName, tableName, columns, table, null);
        StringBuilder builder = new StringBuilder();
        for (String statement : statements) {
            if (!builder.isEmpty()) {
                builder.append(";\n");
            }
            builder.append(statement);
        }
        this.sqlBuilder.append(builder);
    }
}
