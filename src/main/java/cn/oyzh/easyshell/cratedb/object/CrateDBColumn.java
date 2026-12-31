package cn.oyzh.easyshell.cratedb.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBColumnBase;
import cn.oyzh.easyshell.util.cratedb.ShellCrateDBColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * CrateDB 字段。
 * <p>
 * CrateDB 支持 TEXT/VARCHAR/CHARACTER、BOOLEAN、整数家族、REAL/DOUBLE PRECISION、NUMERIC(p,s)、
 * DATE、TIMESTAMP (WITH/WITHOUT TIME ZONE)、IP、GEO_POINT、GEO_SHAPE、OBJECT(policy)、ARRAY(T)
 * 与生成列 {@code GENERATED ALWAYS AS expression}；没有 IDENTITY/SERIAL 自增列，不支持 TIME 列。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class CrateDBColumn extends ShellDBColumnBase implements DBColumn, ObjectCopier<CrateDBColumn> {

    /**
     * 构造 CrateDB 字段
     */
    public CrateDBColumn() {
        super(DBDialect.CRATEDB);
    }

    /**
     * 构造 CrateDB 字段
     *
     * @param name 字段名称
     */
    public CrateDBColumn(String name) {
        this();
        this.setName(name);
    }

    @Override
    protected boolean designMarkChanged() {
        return true;
    }

    @Override
    protected String defaultColumnType() {
        return "INTEGER";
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
    public boolean supportGenerated() {
        return true;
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
        return this.supportString();
    }

    @Override
    public boolean supportString() {
        String type = normalize(this.getType());
        return super.supportString() || type.equals("TEXT") || type.equals("VARCHAR") || type.equals("CHARACTER")
                || type.equals("STRING") || type.equals("IP");
    }

    @Override
    public boolean supportSize() {
        String type = normalize(this.getType());
        return type.equals("VARCHAR") || type.equals("CHARACTER") || type.equals("NUMERIC");
    }

    @Override
    public boolean supportDigits() {
        String type = normalize(this.getType());
        return type.equals("REAL") || type.equals("FLOAT") || type.equals("FLOAT4")
                || type.equals("DOUBLE PRECISION") || type.equals("DOUBLE") || type.equals("FLOAT8")
                || type.equals("NUMERIC") || type.equals("DECIMAL");
    }

    @Override
    public boolean supportInteger() {
        String type = normalize(this.getType());
        return type.equals("BYTE") || type.equals("SMALLINT") || type.equals("SHORT") || type.equals("INT2")
                || type.equals("INTEGER") || type.equals("INT") || type.equals("INT4")
                || type.equals("BIGINT") || type.equals("LONG") || type.equals("INT8");
    }

    @Override
    public boolean supportBigInteger() {
        String type = normalize(this.getType());
        return type.equals("BIGINT") || type.equals("LONG") || type.equals("INT8");
    }

    @Override
    public boolean supportBoolean() {
        String type = normalize(this.getType());
        return type.equals("BOOLEAN") || type.equals("BOOL");
    }

    @Override
    public boolean supportTimestamp() {
        String type = normalize(this.getType());
        return type.startsWith("TIMESTAMP") || type.equals("DATE");
    }

    @Override
    public void copy(CrateDBColumn column) {
        if (column != null) {
            this.copyColumn(column);
            if (column.getSize() == null) {
                Integer size = ShellCrateDBColumnUtil.parseSize(column.getType());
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
    public static DBColumns<CrateDBColumn> toColumns(List<CrateDBColumn> columns) {
        return columns == null ? null : new DBColumns<>(new ArrayList<>(columns));
    }

    /**
     * 判断类型是否为整数家族
     *
     * @param type 类型
     * @return 结果
     */
    public static boolean isIntegerType(String type) {
        String value = normalize(type);
        return value.equals("BYTE") || value.equals("SMALLINT") || value.equals("SHORT") || value.equals("INT2")
                || value.equals("INTEGER") || value.equals("INT") || value.equals("INT4")
                || value.equals("BIGINT") || value.equals("LONG") || value.equals("INT8");
    }

    /**
     * 判断类型是否可带长度/精度
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isSizedType(String type) {
        String value = normalize(type);
        return value.equals("VARCHAR") || value.equals("CHARACTER") || value.equals("CHAR")
                || value.equals("NUMERIC") || value.equals("DECIMAL");
    }

    private static String normalize(String type) {
        String value = StringUtil.blankToDefault(type, "").trim().toUpperCase(Locale.ROOT);
        int index = value.indexOf('(');
        return index > 0 ? value.substring(0, index).trim() : value;
    }
}
