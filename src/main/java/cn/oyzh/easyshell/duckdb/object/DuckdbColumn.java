package cn.oyzh.easyshell.duckdb.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBColumnBase;
import cn.oyzh.easyshell.util.duckdb.ShellDuckdbColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * DuckDB 字段。
 * <p>
 * DuckDB 类型体系接近 PostgreSQL：VARCHAR/TEXT、BOOLEAN、整数家族、
 * DECIMAL(p,s)、DOUBLE、DATE/TIME/TIMESTAMP、BLOB/JSON/UUID 等。
 * 无 IDENTITY/SERIAL，自增通过伴随序列 + {@code DEFAULT nextval('...')} 建模。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class DuckdbColumn extends ShellDBColumnBase implements DBColumn, ObjectCopier<DuckdbColumn> {

    /**
     * 构造 DuckDB 字段
     */
    public DuckdbColumn() {
        super(DBDialect.DUCKDB);
    }

    /**
     * 构造 DuckDB 字段
     *
     * @param name 字段名称
     */
    public DuckdbColumn(String name) {
        this();
        this.setName(name);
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
    protected boolean autoSuggestSize() {
        return true;
    }

    @Override
    public boolean supportAutoIncrement() {
        if (this.isGenerated()) {
            return false;
        }
        return isIntegerType(this.getType());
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
        if (type.equals("BLOB") || type.equals("BYTEA") || type.equals("VARBINARY")) {
            return false;
        }
        return super.supportText() || type.equals("VARCHAR") || type.equals("TEXT")
                || type.equals("JSON") || type.equals("UUID");
    }

    @Override
    public boolean supportString() {
        String type = normalize(this.getType());
        if (type.equals("BLOB") || type.equals("BYTEA") || type.equals("VARBINARY")) {
            return false;
        }
        return super.supportString() || type.equals("VARCHAR") || type.equals("TEXT")
                || type.equals("JSON") || type.equals("UUID");
    }

    @Override
    public boolean supportSize() {
        String type = normalize(this.getType());
        return type.equals("VARCHAR") || type.equals("TEXT") || type.equals("CHAR")
                || type.equals("DECIMAL") || type.equals("NUMERIC") || type.equals("BLOB");
    }

    @Override
    public void copy(DuckdbColumn column) {
        if (column != null) {
            this.copyColumn(column);
            this.setType(ShellDuckdbColumnUtil.normalizeType(column.getType()));
            if (column.getSize() == null) {
                Integer size = ShellDuckdbColumnUtil.parseSize(column.getType());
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
    public static DBColumns<DuckdbColumn> toColumns(List<DuckdbColumn> columns) {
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
        return value.equals("TINYINT") || value.equals("SMALLINT") || value.equals("INTEGER")
                || value.equals("INT") || value.equals("BIGINT") || value.equals("HUGEINT")
                || value.equals("UTINYINT") || value.equals("USMALLINT")
                || value.equals("UINTEGER") || value.equals("UBIGINT") || value.equals("UHUGEINT");
    }

    /**
     * 判断类型是否可带长度/精度
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isSizedType(String type) {
        String value = normalize(type);
        return value.equals("VARCHAR") || value.equals("TEXT") || value.equals("CHAR")
                || value.equals("DECIMAL") || value.equals("NUMERIC");
    }

    private static String normalize(String type) {
        String value = StringUtil.blankToDefault(type, "").trim().toUpperCase(Locale.ROOT);
        int index = value.indexOf('(');
        return index > 0 ? value.substring(0, index).trim() : value;
    }

    // ===== 自增伴随序列参数（DuckDB 无 IDENTITY/SERIAL，用序列 + DEFAULT nextval 模拟） =====

    private String sequenceStart;

    private String sequenceIncrement;

    private String sequenceMin;

    private String sequenceMax;

    private boolean sequenceCycle;

    /**
     * 获取Sequence开始。
     *
     * @return 处理结果。
     */
    public String getSequenceStart() {
        return this.sequenceStart;
    }

    /**
     * 设置Sequence开始。
     *
     * @param sequenceStart sequence开始。
     */
    public void setSequenceStart(String sequenceStart) {
        this.sequenceStart = sequenceStart;
    }

    /**
     * 获取SequenceIncrement。
     *
     * @return 处理结果。
     */
    public String getSequenceIncrement() {
        return this.sequenceIncrement;
    }

    /**
     * 设置SequenceIncrement。
     *
     * @param sequenceIncrement 参数 sequenceIncrement。
     */
    public void setSequenceIncrement(String sequenceIncrement) {
        this.sequenceIncrement = sequenceIncrement;
    }

    /**
     * 获取SequenceMin。
     *
     * @return 处理结果。
     */
    public String getSequenceMin() {
        return this.sequenceMin;
    }

    /**
     * 设置SequenceMin。
     *
     * @param sequenceMin 参数 sequenceMin。
     */
    public void setSequenceMin(String sequenceMin) {
        this.sequenceMin = sequenceMin;
    }

    /**
     * 获取SequenceMax。
     *
     * @return 处理结果。
     */
    public String getSequenceMax() {
        return this.sequenceMax;
    }

    /**
     * 设置SequenceMax。
     *
     * @param sequenceMax 参数 sequenceMax。
     */
    public void setSequenceMax(String sequenceMax) {
        this.sequenceMax = sequenceMax;
    }

    /**
     * 判断是否SequenceCycle。
     *
     * @return 判断结果。
     */
    public boolean isSequenceCycle() {
        return this.sequenceCycle;
    }

    /**
     * 设置SequenceCycle。
     *
     * @param sequenceCycle 参数 sequenceCycle。
     */
    public void setSequenceCycle(boolean sequenceCycle) {
        this.sequenceCycle = sequenceCycle;
    }
}