package cn.oyzh.easyshell.sqlite.column;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.easyshell.util.sqlite.ShellSqliteColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.object.DBObject;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * SQLite 字段。
 *
 * @author oyzh
 * @since 2026-11-02
 */
public class SQLiteColumn extends DBObject implements DBColumn, ObjectCopier<SQLiteColumn> {

    /**
     * 普通列类型。
     */
    public static final String KIND_NORMAL = "NORMAL";

    /**
     * 生成列类型。
     */
    public static final String KIND_GENERATED = "GENERATED";

    /**
     * 字段类型属性。
     */
    private StringProperty typeProperty;

    /**
     * 主键属性。
     */
    private BooleanProperty primaryKeyProperty;

    /**
     * 是否隐藏字段。
     */
    private boolean hidden;

    /**
     * 是否唯一。
     */
    private boolean unique;

    /**
     * 排序规则。
     */
    private String collate;

    /**
     * 字段检查约束。
     */
    private String check;

    /**
     * 构造 SQLite 字段。
     */
    public SQLiteColumn() {
    }

    /**
     * 构造 SQLite 字段。
     *
     * @param name 字段名称
     */
    public SQLiteColumn(String name) {
        this.setName(name);
    }

    /**
     * 获取字段类型。
     *
     * @return 字段类型
     */
    @Override
    public String getType() {
        return this.typeProperty().get();
    }

    /**
     * 判断当前字段是否支持文本。
     *
     * <p>SQLite 主键仅对文本亲和类型开放文本编辑，其他字段按非二进制类型处理。</p>
     *
     * @return 支持文本返回 {@code true}
     */
    @Override
    public boolean supportText() {
        if (this.isPrimaryKey()) {
            return ShellSqliteColumnUtil.isTextType(this.getType());
        }
        return !DBColumn.super.supportBinary();
    }

    /**
     * 判断当前字段是否支持字符串。
     *
     * <p>SQLite 主键仅对文本亲和类型开放字符串编辑，其他字段按非二进制类型处理。</p>
     *
     * @return 支持字符串返回 {@code true}
     */
    @Override
    public boolean supportString() {
        if (this.isPrimaryKey()) {
            return ShellSqliteColumnUtil.isTextType(this.getType());
        }
        return !DBColumn.super.supportBinary();
    }

    /**
     * 设置字段类型。
     *
     * @param type 字段类型
     */
    @Override
    public void setType(String type) {
        this.typeProperty().set(type);
        super.putData("type", type);
    }

    /**
     * 获取字段类型属性。
     *
     * @return 字段类型属性
     */
    public StringProperty typeProperty() {
        if (this.typeProperty == null) {
            this.typeProperty = new SimpleStringProperty();
        }
        return this.typeProperty;
    }

    /**
     * 判断字段是否为主键。
     *
     * @return 主键返回 {@code true}
     */
    @Override
    public boolean isPrimaryKey() {
        return this.primaryKeyProperty().get();
    }

    /**
     * 判断字段是否可为空。
     *
     * <p>SQLite 新字段在未显式声明 NOT NULL 时默认可为空。</p>
     *
     * @return 可为空返回 {@code true}
     */
    @Override
    public boolean isNullable() {
        Boolean nullable = this.getNullable();
        return nullable == null || nullable;
    }

    /**
     * 设置字段是否为主键。
     *
     * @param primaryKey 是否为主键
     */
    @Override
    public void setPrimaryKey(boolean primaryKey) {
        this.primaryKeyProperty().set(primaryKey);
        super.putData("primaryKey", primaryKey);
    }

    /**
     * 获取主键属性。
     *
     * @return 主键属性
     */
    public BooleanProperty primaryKeyProperty() {
        if (this.primaryKeyProperty == null) {
            this.primaryKeyProperty = new SimpleBooleanProperty();
        }
        return this.primaryKeyProperty;
    }

    /**
     * 判断字段是否隐藏。
     *
     * @return 隐藏返回 {@code true}
     */
    public boolean isHidden() {
        return this.hidden;
    }

    /**
     * 设置字段是否隐藏。
     *
     * @param hidden 是否隐藏
     */
    public void setHidden(boolean hidden) {
        this.hidden = hidden;
        super.putOriginalData("hidden", hidden);
    }

    /**
     * 判断字段是否唯一。
     *
     * @return 唯一返回 {@code true}
     */
    public boolean isUnique() {
        return this.unique;
    }

    /**
     * 设置字段是否唯一。
     *
     * @param unique 是否唯一
     */
    public void setUnique(boolean unique) {
        this.unique = unique;
        super.putOriginalData("unique", unique);
    }

    /**
     * 获取字段排序规则。
     *
     * @return 排序规则
     */
    public String getCollate() {
        return this.collate;
    }

    /**
     * 设置字段排序规则。
     *
     * @param collate 排序规则
     */
    public void setCollate(String collate) {
        this.collate = collate;
        super.putOriginalData("collate", collate);
    }

    /**
     * 获取字段检查约束。
     *
     * @return 检查约束
     */
    public String getCheck() {
        return this.check;
    }

    /**
     * 设置字段检查约束。
     *
     * @param check 检查约束
     */
    public void setCheck(String check) {
        this.check = check;
        super.putOriginalData("check", check);
    }

    /**
     * 清理当前字段类型不适用的属性。
     */
    public void normalizeGeneratedAttributes() {
        if (this.isGenerated()) {
            this.setDefaultValue(null);
            this.setAutoIncrement(false);
        } else {
            this.setGeneratedStorage(null);
            this.setGeneratedExpression(null);
        }
    }

    /**
     * 复制 SQLite 字段。
     *
     * @param column 源字段
     */
    @Override
    public void copy(SQLiteColumn column) {
        if (column != null) {
            this.copyColumn(column);
            this.setCheck(column.getCheck());
            this.setHidden(column.isHidden());
            this.setUnique(column.isUnique());
            this.setCollate(column.getCollate());
            this.setType(ShellSqliteColumnUtil.normalizeType(column.getType()));
            this.setSize(column.getSize() == null ? ShellSqliteColumnUtil.parseSize(column.getType()) : column.getSize());
        }
    }

    /**
     * 获取数据库方言。
     *
     * @return SQLite 方言
     */
    @Override
    public DBDialect getDialect() {
        return DBDialect.SQLITE;
    }

    /**
     * 判断字段是否为日期类型。
     *
     * @return 日期类型返回 {@code true}
     */
    @Override
    public boolean isDateType() {
        return ShellSqliteColumnUtil.isDateType(this.getType());
    }

    /**
     * 判断字段是否为日期时间类型。
     *
     * @return 日期时间类型返回 {@code true}
     */
    @Override
    public boolean isDateTimeType() {
        return ShellSqliteColumnUtil.isDateTimeType(this.getType());
    }

    /**
     * 判断字段是否为时间类型。
     *
     * @return 时间类型返回 {@code true}
     */
    @Override
    public boolean isTimeType() {
        return ShellSqliteColumnUtil.isTimeType(this.getType());
    }
}
