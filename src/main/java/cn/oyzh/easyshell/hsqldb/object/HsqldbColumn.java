package cn.oyzh.easyshell.hsqldb.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.easyshell.util.hsqldb.ShellHsqldbColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.easyshell.db.ShellDBColumnControlHelper;
import cn.oyzh.easyshell.db.base.ShellDBColumnBase;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;

/**
 * Hsqldb 字段。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class HsqldbColumn extends ShellDBColumnBase implements DBColumn, ObjectCopier<HsqldbColumn> {

    static {
        ShellHsqldbColumnUtil.init();
    }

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
        return "CHARACTER VARYING";
    }

    @Override
    protected boolean autoSuggestSize() {
        return true;
    }

    /**
     * 是否唯一。
     */
    private boolean unique;

    /**
     * 字段检查约束。
     */
    private String check;

    /**
     * 数据库中的检查约束名称。
     */
    private String checkName;

    /**
     * 是否隐藏字段。
     */
    private boolean hidden;

    /**
     * 构造 Hsqldb 字段。
     */
    public HsqldbColumn() {
        super(DBDialect.HSQLDB);
    }

    /**
     * 构造 Hsqldb 字段。
     *
     * @param name 字段名称
     */
    public HsqldbColumn(String name) {
        this();
        this.setName(name);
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
     * 获取数据库中的检查约束名称。
     *
     * @return 检查约束名称
     */
    public String getCheckName() {
        return this.checkName;
    }

    /**
     * 设置数据库中的检查约束名称。
     *
     * @param checkName 检查约束名称
     */
    public void setCheckName(String checkName) {
        this.checkName = checkName;
        super.putOriginalData("checkName", checkName);
    }

    /**
     * 字段检查约束是否变更。
     *
     * @return 变更结果
     */
    public boolean isCheckChanged() {
        return super.checkOriginalData("check", this.check);
    }

    /**
     * 清理当前字段类型不适用的属性。
     */
    public void normalizeGeneratedAttributes() {
        if (this.isGenerated()) {
            this.setAutoIncrement(false);
            this.setDefaultValue(null);
        } else {
            this.setGeneratedExpression(null);
        }
    }

    @Override
    public void copy(HsqldbColumn column) {
        if (column != null) {
            this.copyColumn(column);
            this.setCheck(column.getCheck());
            this.setHidden(column.isHidden());
            this.setUnique(column.isUnique());
            this.setCheckName(column.getCheckName());
            this.setType(ShellHsqldbColumnUtil.normalizeType(column.getType()));
            this.setSize(column.getSize() == null ? ShellHsqldbColumnUtil.parseSize(column.getType()) : column.getSize());
            this.setDigits(column.getDigits() == null ? ShellHsqldbColumnUtil.parseDigits(column.getType()) : column.getDigits());
        }
    }

}
