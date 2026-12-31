package cn.oyzh.easyshell.questdb.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.easyshell.db.base.ShellDBColumnBase;
import cn.oyzh.easyshell.util.questdb.ShellQuestdbColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * QuestDB 字段。
 * <p>
 * QuestDB 的列是强类型时序列：不支持 DEFAULT、自增、主键与生成列表达式，
 * 但 SYMBOL 列可以带 BITMAP 索引（{@code indexed}），表可以指定唯一的时间戳列（{@code designated}）。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class QuestdbColumn extends ShellDBColumnBase implements DBColumn, ObjectCopier<QuestdbColumn> {

    /**
     * 构造 QuestDB 字段
     */
    public QuestdbColumn() {
        super(DBDialect.QUESTDB);
    }

    /**
     * 构造 QuestDB 字段
     *
     * @param name 字段名称
     */
    public QuestdbColumn(String name) {
        this();
        this.setName(name);
    }

    @Override
    protected boolean designMarkChanged() {
        return true;
    }

    @Override
    protected String defaultColumnType() {
        return "LONG";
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
     * 是否为 SYMBOL 类型（QuestDB 只有 SYMBOL 列支持索引）
     *
     * @return 结果
     */
    public boolean isSymbol() {
        return "SYMBOL".equals(ShellQuestdbColumnUtil.normalizeType(this.getType()));
    }

    /**
     * 是否支持索引（SYMBOL 类型列）
     *
     * @return 结果
     */
    public boolean supportIndexed() {
        return this.isSymbol();
    }

    /**
     * 是否开启 BITMAP 索引（仅 SYMBOL 列可开启）
     *
     * @return 结果
     */
    public boolean isIndexed() {
        return Boolean.TRUE.equals(this.getData("indexed"));
    }

    /**
     * 设置是否开启 BITMAP 索引
     *
     * @param indexed 结果
     */
    public void setIndexed(boolean indexed) {
        this.putData("indexed", indexed);
    }

    /**
     * 是否为表的指定时间戳列（目录上下文，不算用户编辑）
     *
     * @return 结果
     */
    public boolean isDesignated() {
        return Boolean.TRUE.equals(this.getData("designated"));
    }

    /**
     * 设置是否为表的指定时间戳列
     *
     * @param designated 结果
     */
    public void setDesignated(boolean designated) {
        this.putContextData("designated", designated);
    }

    /**
     * 是否属于 DEDUP UPSERT KEYS（目录上下文，不算用户编辑）
     *
     * @return 结果
     */
    public boolean isUpsertKey() {
        return Boolean.TRUE.equals(this.getData("upsertKey"));
    }

    /**
     * 设置是否属于 DEDUP UPSERT KEYS
     *
     * @param upsertKey 结果
     */
    public void setUpsertKey(boolean upsertKey) {
        this.putContextData("upsertKey", upsertKey);
    }

    /**
     * 获取索引类型（目录上下文，如 BITMAP）
     *
     * @return 索引类型
     */
    public String getIndexType() {
        return this.getDataString("indexType");
    }

    /**
     * 设置索引类型
     *
     * @param indexType 索引类型
     */
    public void setIndexType(String indexType) {
        this.putContextData("indexType", indexType);
    }

    @Override
    public void copy(QuestdbColumn column) {
        if (column != null) {
            this.copyColumn(column);
            this.setType(ShellQuestdbColumnUtil.normalizeType(column.getType()));
            if (column.getSize() == null) {
                Integer size = ShellQuestdbColumnUtil.parseSize(column.getType());
                if (size != null) {
                    this.setSize(size);
                }
            }
            this.setIndexed(column.isIndexed());
            this.setDesignated(column.isDesignated());
            this.setUpsertKey(column.isUpsertKey());
            this.setIndexType(column.getIndexType());
        }
    }

    /**
     * 设置字段列表
     *
     * @param columns 字段列表
     * @return 字段集合
     */
    public static DBColumns<QuestdbColumn> toColumns(List<QuestdbColumn> columns) {
        return columns == null ? null : new DBColumns<>(new ArrayList<>(columns));
    }

    /**
     * 判断类型是否可带长度
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isSizedType(String type) {
        String value = ShellQuestdbColumnUtil.normalizeType(type);
        return value.equals("VARCHAR") || value.equals("STRING") || value.equals("DECIMAL");
    }

    /**
     * 获取带长度/精度的类型名
     *
     * @return 类型名
     */
    public String typeName() {
        String type = ShellQuestdbColumnUtil.normalizeType(this.getType());
        if ("DECIMAL".equalsIgnoreCase(type)) {
            Integer size = this.getSize();
            Integer digits = this.getDigits();
            if (size != null && digits != null) {
                return "DECIMAL(" + size + "," + digits + ")";
            }
            if (size != null) {
                return "DECIMAL(" + size + ",0)";
            }
            return "DECIMAL";
        }
        if (this.supportSize() && this.getSize() != null && this.getSize() > 0) {
            return type.toUpperCase(Locale.ROOT) + "(" + this.getSize() + ")";
        }
        return type.toUpperCase(Locale.ROOT);
    }
}
