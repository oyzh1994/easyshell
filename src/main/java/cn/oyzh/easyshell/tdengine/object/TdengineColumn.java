package cn.oyzh.easyshell.tdengine.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBColumnBase;
import cn.oyzh.easyshell.util.tdengine.ShellTdengineColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * TDengine 字段。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class TdengineColumn extends ShellDBColumnBase implements DBColumn, ObjectCopier<TdengineColumn> {

    public TdengineColumn() {
        super(DBDialect.TDENGINE);
        ShellTdengineColumnUtil.init();
    }

    public TdengineColumn(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void setType(String type) {
        String value = ShellTdengineColumnUtil.canonicalType(type);
        this.typeProperty().set(value);
        this.putData("type", value);
    }

    @Override
    protected boolean designMarkChanged() {
        return true;
    }

    @Override
    protected String defaultColumnType() {
        return "VARCHAR";
    }

    @Override
    protected boolean upperCaseColumnType() {
        return true;
    }

    @Override
    protected boolean autoSuggestSize() {
        return true;
    }

    @Override
    public boolean supportAutoIncrement() {
        return false;
    }

    @Override
    public boolean supportDefaultValue() {
        return false;
    }

    /**
     * 是否超级表标签列
     *
     * @return 是否标签列
     */
    public boolean isTag() {
        return Boolean.TRUE.equals(this.getData("tag"));
    }

    /**
     * 设置是否超级表标签列
     *
     * @param tag 是否标签列
     */
    public void setTag(boolean tag) {
        this.putData("tag", tag);
    }

    /**
     * 标签列属性是否变更
     *
     * @return 是否变更
     */
    public boolean isTagChanged() {
        return this.checkOriginalData("tag", this.isTag());
    }

    @Override
    public boolean supportText() {
        String type = normalize(this.getType());
        return "VARCHAR".equals(type) || "NCHAR".equals(type) || "BINARY".equals(type)
                || "VARBINARY".equals(type) || "JSON".equals(type);
    }

    @Override
    public boolean supportSize() {
        String type = normalize(this.getType());
        return "VARCHAR".equals(type) || "NCHAR".equals(type) || "BINARY".equals(type)
                || "VARBINARY".equals(type) || "GEOMETRY".equals(type);
    }

    @Override
    public void copy(TdengineColumn column) {
        if (column != null) {
            this.copyColumn(column);
            this.setType(ShellTdengineColumnUtil.normalizeType(column.getType()));
            this.setTag(column.isTag());
            if (column.getSize() == null) {
                Integer size = ShellTdengineColumnUtil.parseSize(column.getType());
                if (size != null) {
                    this.setSize(size);
                }
            }
        }
    }

    /**
     * 设置字段列表
     *
     * @param columns 字段列表
     * @return 字段集合
     */
    public static DBColumns<TdengineColumn> toColumns(List<TdengineColumn> columns) {
        return columns == null ? null : new DBColumns<>(new ArrayList<>(columns));
    }

    private static String normalize(String type) {
        String value = StringUtil.blankToDefault(type, "").trim().toUpperCase(Locale.ROOT);
        int index = value.indexOf('(');
        return (index > 0 ? value.substring(0, index) : value).replaceAll("\\s+", " ").trim();
    }
}
