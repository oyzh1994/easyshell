package cn.oyzh.easyshell.sqlite.index;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.sqlite.generator.SQLiteGeneratorUtil;
import cn.oyzh.easyshell.sqlite.schema.SQLiteSchemaManager;
import cn.oyzh.easyshell.sqlite.schema.SQLiteSchemaObject;
import cn.oyzh.fx.db.DBIndex;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.regex.Pattern;

/**
 * SQLite 索引。
 *
 * <p>公共字段与状态维护逻辑已提升至 {@link DBIndex}，
 * 此类仅保留 SQLite 特有的唯一性 SQL 解析与定义语句归一化能力。</p>
 *
 * @author oyzh
 * @since 2026-11-02
 */
public class SQLiteIndex extends DBObject implements DBIndex, ObjectCopier<SQLiteIndex> {

    private static final Pattern UNIQUE_INDEX = Pattern.compile(
            "(?is)^\\s*CREATE\\s+UNIQUE\\s+INDEX\\b");

    public SQLiteIndex() {
    }

    public SQLiteIndex(String name) {
        this.setName(name);
    }

    @Override
    public boolean isUnique() {
        return UNIQUE_INDEX.matcher(
                StringUtil.blankToDefault(this.getDefinition(), "")).find();
    }

    @Override
    public void setUnique(boolean unique) {
        String sql = StringUtil.blankToDefault(this.getDefinition(), "").trim();
        if (sql.isEmpty()) {
            return;
        }
        if (unique) {
            if (!this.isUnique()) {
                int index = sql.toUpperCase().indexOf("INDEX");
                if (index >= 0) {
                    sql = sql.substring(0, index) + "UNIQUE " + sql.substring(index);
                }
            }
        } else {
            sql = sql.replaceFirst("(?is)^(\\s*CREATE\\s+)UNIQUE\\s+(INDEX\\b)", "$1$2");
        }
        this.setDefinition(sql);
    }

    @Override
    public boolean isInvalid() {
        return StringUtil.isBlank(this.getName()) || StringUtil.isBlank(this.getDefinition());
    }

    /**
     * 归一化索引定义语句中的对象名和所属表引用。
     *
     * @param previousTable 原表名称
     * @param targetTable   目标表名称
     * @return 归一化后的定义语句
     */
    public String normalizedDefinition(String previousTable, String targetTable) {
        String sql = SQLiteSchemaManager.replaceCreateObjectName(
                StringUtil.blankToDefault(this.getDefinition(), "").trim(), this.getName());
        String oldTable = StringUtil.blankToDefault(this.getTableName(), previousTable);
        if (StringUtil.isNotBlank(oldTable) && StringUtil.isNotBlank(targetTable)) {
            sql = SQLiteSchemaManager.replaceTableReference(sql, oldTable, targetTable);
        }
        return sql;
    }

    @Override
    public void copy(SQLiteIndex index) {
        if (index == null) {
            return;
        }
        this.copyIndex(index);
        this.setOriginalName(index.originalName());
        this.setOriginalDefinition(index.getOriginalDefinition());
    }

    public static SQLiteIndex of(SQLiteSchemaObject object) {
        SQLiteIndex index = new SQLiteIndex();
        index.setName(object.getName());
        index.setDefinition(object.getSql());
        index.setTableName(object.getTableName());
        return index;
    }

    public static SQLiteIndex newIndex(String tableName, String columnName) {
        SQLiteIndex index = new SQLiteIndex();
        index.setName(DBUtil.genIndexName());
        index.setDefinition("CREATE INDEX " + SQLiteGeneratorUtil.quote(index.getName())
                + " ON " + SQLiteGeneratorUtil.quote(tableName) + " ("
                + (StringUtil.isBlank(columnName) ? "" : SQLiteGeneratorUtil.quote(columnName)) + ");");
        index.setTableName(tableName);
        index.setCreated(true);
        return index;
    }
}
