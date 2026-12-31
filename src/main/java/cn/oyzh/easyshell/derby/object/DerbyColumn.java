package cn.oyzh.easyshell.derby.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.easyshell.util.derby.ShellDerbyColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.easyshell.db.ShellDBColumnControlHelper;
import cn.oyzh.easyshell.db.base.ShellDBColumnBase;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;

/**
 * Derby 字段。
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class DerbyColumn extends ShellDBColumnBase implements DBColumn, ObjectCopier<DerbyColumn> {

    static {
        ShellDerbyColumnUtil.init();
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
        return false;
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
     * 自增列起始值。
     */
    private Long identityStart;

    /**
     * 自增列步长。
     */
    private Long identityIncrement;

    /**
     * 获取自增列起始值。
     *
     * @return 起始值
     */
    public Long getIdentityStart() {
        return this.identityStart;
    }

    /**
     * 设置自增列起始值。
     *
     * @param identityStart 起始值
     */
    public void setIdentityStart(Long identityStart) {
        this.identityStart = identityStart;
        if (identityStart != null) {
            super.putData("identityStart", identityStart);
        }
    }

    /**
     * 获取自增列步长。
     *
     * @return 步长
     */
    public Long getIdentityIncrement() {
        return this.identityIncrement;
    }

    /**
     * 设置自增列步长。
     *
     * @param identityIncrement 步长
     */
    public void setIdentityIncrement(Long identityIncrement) {
        this.identityIncrement = identityIncrement;
        if (identityIncrement != null) {
            super.putData("identityIncrement", identityIncrement);
        }
    }

    /**
     * 构造 Derby 字段。
     */
    public DerbyColumn() {
        super(DBDialect.DERBY);
    }

    /**
     * 构造 Derby 字段。
     *
     * @param name 字段名称
     */
    public DerbyColumn(String name) {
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
    public void copy(DerbyColumn column) {
        if (column != null) {
            this.copyColumn(column);
            this.setCheck(column.getCheck());
            this.setHidden(column.isHidden());
            this.setUnique(column.isUnique());
            this.setCheckName(column.getCheckName());
            this.setIdentityStart(column.getIdentityStart());
            this.setIdentityIncrement(column.getIdentityIncrement());
            this.setType(ShellDerbyColumnUtil.normalizeType(column.getType()));
            this.setSize(column.getSize() == null ? ShellDerbyColumnUtil.parseSize(column.getType()) : column.getSize());
            this.setDigits(column.getDigits() == null ? ShellDerbyColumnUtil.parseDigits(column.getType()) : column.getDigits());
        }
    }

}
