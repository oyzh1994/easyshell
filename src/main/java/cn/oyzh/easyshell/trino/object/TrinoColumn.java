package cn.oyzh.easyshell.trino.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.easyshell.db.base.ShellDBColumnBase;
import cn.oyzh.easyshell.trino.ShellTrinoHelper;
import cn.oyzh.easyshell.util.trino.ShellTrinoColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Trino 字段。
 * <p>
 * 支持标量类型（TINYINT/SMALLINT/INT/BIGINT/FLOAT/DOUBLE/DECIMAL/BOOLEAN/STRING/VARCHAR/CHAR/
 * DATE/TIMESTAMP/BINARY）与复杂类型（ARRAY/MAP/STRUCT/UNIONTYPE）。复杂类型的完整定义保存在
 * {@code fullType} 中（如 {@code array(varchar)}），{@code type} 只保存基础类型名；
 * 支持列注释与默认值（DEFAULT 约束），无分区列概念。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class TrinoColumn extends ShellDBColumnBase implements DBColumn, ObjectCopier<TrinoColumn> {

    /**
     * 构造 Trino 字段
     */
    public TrinoColumn() {
        super(DBDialect.TRINO);
    }

    /**
     * 构造 Trino 字段
     *
     * @param name 字段名称
     */
    public TrinoColumn(String name) {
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
    public boolean supportAutoIncrement() {
        return false;
    }

    @Override
    public boolean supportDefaultValue() {
        // Trino 435 的 CREATE TABLE / ALTER TABLE 语法不支持列 DEFAULT 约束
        return false;
    }

    /**
     * 获取完整类型定义（复杂类型如 {@code array<string>}）
     *
     * @return 完整类型定义
     */
    public String getFullType() {
        return this.getDataString("fullType");
    }

    /**
     * 设置完整类型定义
     *
     * @param fullType 完整类型定义
     */
    public void setFullType(String fullType) {
        this.putContextData("fullType", fullType);
    }

    @Override
    public void copy(TrinoColumn column) {
        if (column != null) {
            this.copyColumn(column);
            this.setType(column.getType());
            this.setFullType(column.getFullType());
        }
    }

    /**
     * 转换为字段集合
     *
     * @param columns 字段列表
     * @return 字段集合
     */
    public static DBColumns<TrinoColumn> toColumns(List<TrinoColumn> columns) {
        return columns == null ? null : new DBColumns<>(new ArrayList<>(columns));
    }

    /**
     * 获取用于 DDL 的完整类型名
     *
     * @return 类型名
     */
    public String typeName() {
        return ShellTrinoColumnUtil.toDdlType(this);
    }

    /**
     * 获取带数据库限定的字段引用
     *
     * @return 字段引用
     */
    public String qualifiedName() {
        return ShellTrinoHelper.quote(this.getName());
    }

    /**
     * 获取规范化基础类型
     *
     * @return 基础类型
     */
    public String baseType() {
        return ShellTrinoColumnUtil.normalizeType(this.getType());
    }

    /**
     * 是否复杂类型
     *
     * @return 结果
     */
    public boolean isComplexType() {
        return ShellTrinoColumnUtil.isComplexType(this.getType());
    }

    /**
     * 是否字符串类型
     *
     * @return 结果
     */
    public boolean isStringType() {
        return ShellTrinoColumnUtil.isTextType(this.getType());
    }

    /**
     * 获取大写基础类型
     *
     * @return 基础类型
     */
    public String upperType() {
        return this.baseType().toUpperCase(Locale.ROOT);
    }
}
