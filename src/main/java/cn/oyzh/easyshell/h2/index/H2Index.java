package cn.oyzh.easyshell.h2.index;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.h2.generator.H2GeneratorUtil;
import cn.oyzh.easyshell.h2.schema.H2SchemaManager;
import cn.oyzh.easyshell.h2.schema.H2SchemaObject;
import cn.oyzh.fx.db.DBIndex;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.regex.Pattern;

/**
 * H2 索引。
 *
 * <p>公共字段与状态维护逻辑已提升至 {@link DBIndex}，
 * 此类仅保留 H2 特有的唯一性 SQL 解析与定义语句归一化能力。</p>
 *
 * @author oyzh
 * @since 2026-11-02
 */
public class H2Index extends DBObject implements DBIndex, ObjectCopier<H2Index> {

    private static final Pattern UNIQUE_INDEX = Pattern.compile(
            "(?is)^\\s*CREATE\\s+UNIQUE\\s+(?:(?:HASH|SPATIAL)\\s+)?INDEX\\b");

    public H2Index() {
    }

    public H2Index(String name) {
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
        String sql = H2SchemaManager.replaceCreateObjectName(
                StringUtil.blankToDefault(this.getDefinition(), "").trim(), this.getName());
        String oldTable = StringUtil.blankToDefault(this.getTableName(), previousTable);
        if (StringUtil.isNotBlank(oldTable) && StringUtil.isNotBlank(targetTable)) {
            sql = H2SchemaManager.replaceTableReference(sql, oldTable, targetTable);
        }
        return sql;
    }

    @Override
    public void copy(H2Index index) {
        if (index == null) {
            return;
        }
        this.copyIndex(index);
        this.setOriginalName(index.originalName());
        this.setOriginalDefinition(index.getOriginalDefinition());
    }

    public static H2Index of(H2SchemaObject object) {
        H2Index index = new H2Index();
        index.setName(object.getName());
        index.setDefinition(object.getSql());
        index.setTableName(object.getTableName());
        return index;
    }

    public static H2Index newIndex(String tableName, String columnName) {
        H2Index index = new H2Index();
        index.setName(DBUtil.genIndexName());
        index.setDefinition("CREATE INDEX " + H2GeneratorUtil.quote(index.getName())
                + " ON " + H2GeneratorUtil.quote(tableName) + " ("
                + (StringUtil.isBlank(columnName) ? "" : H2GeneratorUtil.quote(columnName)) + ");");
        index.setTableName(tableName);
        index.setCreated(true);
        return index;
    }
}
