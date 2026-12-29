package cn.oyzh.easyshell.clickhouse.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBColumnBase;
import cn.oyzh.easyshell.util.clickhouse.ShellClickhouseColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * ClickHouse 字段。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ClickhouseColumn extends ShellDBColumnBase implements DBColumn, ObjectCopier<ClickhouseColumn> {

    public ClickhouseColumn() {
        super(DBDialect.CLICKHOUSE);
        ShellClickhouseColumnUtil.init();
    }

    public ClickhouseColumn(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void setType(String type) {
        String value = ShellClickhouseColumnUtil.canonicalType(type);
        this.typeProperty().set(value);
        this.putData("type", value);
    }

    @Override
    protected boolean designMarkChanged() {
        return true;
    }

    @Override
    protected String defaultColumnType() {
        return "String";
    }

    @Override
    protected boolean upperCaseColumnType() {
        return false;
    }

    @Override
    protected boolean autoSuggestSize() {
        return false;
    }

    @Override
    public boolean supportAutoIncrement() {
        return false;
    }

    @Override
    public boolean supportDefaultValue() {
        if (this.isGenerated()) {
            return false;
        }
        return super.supportDefaultValue();
    }

    @Override
    public boolean supportText() {
        String type = normalize(this.getType());
        if (type.contains("INT") || type.contains("FLOAT") || type.equals("DECIMAL")
                || type.equals("BOOL") || type.equals("DATE") || type.equals("DATETIME")) {
            return false;
        }
        return super.supportText() || type.equals("STRING") || type.equals("FIXEDSTRING")
                || type.equals("UUID") || type.equals("ENUM8") || type.equals("ENUM16");
    }

    @Override
    public boolean supportString() {
        return this.supportText();
    }

    @Override
    public boolean supportSize() {
        String type = normalize(this.getType());
        return type.equals("VARCHAR") || type.equals("TEXT") || type.equals("CHAR")
                || type.equals("DECIMAL") || type.equals("NUMERIC") || type.equals("BLOB");
    }

    @Override
    public void copy(ClickhouseColumn column) {
        if (column != null) {
            this.copyColumn(column);
            this.setType(ShellClickhouseColumnUtil.normalizeType(column.getType()));
            if (column.getSize() == null) {
                Integer size = ShellClickhouseColumnUtil.parseSize(column.getType());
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
    public static DBColumns<ClickhouseColumn> toColumns(List<ClickhouseColumn> columns) {
        return columns == null ? null : new DBColumns<>(new ArrayList<>(columns));
    }

    private static String normalize(String type) {
        String value = StringUtil.blankToDefault(type, "").trim().toUpperCase(Locale.ROOT);
        int index = value.indexOf('(');
        return index > 0 ? value.substring(0, index).trim() : value;
    }
}