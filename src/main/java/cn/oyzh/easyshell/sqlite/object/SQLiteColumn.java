package cn.oyzh.easyshell.sqlite.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.util.sqlite.ShellSqliteColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.easyshell.db.ShellDBColumnControlHelper;
import cn.oyzh.easyshell.db.base.ShellDBColumnBase;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;

/**
 * SQLite 字段。
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class SQLiteColumn extends ShellDBColumnBase implements DBColumn, ObjectCopier<SQLiteColumn> {

    /**
     * 创建唯一选择控件
     *
     * @return 唯一选择控件
     */
    public FXCheckBox getUniqueControl() {
        return ShellDBColumnControlHelper.uniqueControl(this, this::isUnique, this::setUnique, true);
    }

    @Override
    protected boolean designMarkChanged() {
        return true;
    }

    @Override
    protected String defaultColumnType() {
        return "TEXT";
    }

    @Override
    protected boolean autoSuggestSize() {
        return false;
    }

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
        super(DBDialect.SQLITE);
    }

    /**
     * 构造 SQLite 字段。
     *
     * @param name 字段名称
     */
    public SQLiteColumn(String name) {
        this();
        this.setName(name);
    }

    @Override
    public boolean supportText() {
        if (this.isPrimaryKey()) {
            return ShellSqliteColumnUtil.isTextType(this.getType());
        }
        return !super.supportBinary();
    }

    @Override
    public boolean supportString() {
        if (this.isPrimaryKey()) {
            return ShellSqliteColumnUtil.isTextType(this.getType());
        }
        return !super.supportBinary();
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

    @Override
    public void setGeneratedExpression(String generatedExpression) {
        super.setGeneratedExpression(generatedExpression);
        if (StringUtil.isNotBlank(generatedExpression)) {
            super.setGenerated(true);
        }
    }

    @Override
    public void setGeneratedStorage(String generatedStorage) {
        super.setGeneratedStorage(generatedStorage);
        // VIRTUAL/STORED 不只影响建表 SQL，字段信息标签与记录可写性也依赖该标记。
        this.setVirtual(StringUtil.equalsIgnoreCase(generatedStorage, "VIRTUAL"));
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

}
