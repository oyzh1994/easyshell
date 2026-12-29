package cn.oyzh.easyshell.db.base;

import cn.oyzh.easyshell.db.ShellDBColumnControlHelper;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnBase;
import cn.oyzh.fx.db.ui.DBFiledTypeComboBox;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;

/**
 * 字段模型公共基类
 * <p>
 * 表设计页的编辑控件通过 FXML 的 {@code valueName} 反射调用实例方法（如
 * {@code valueName="nameControl"} → {@code getNameControl()}），因此控件入口必须
 * 落在模型实例上。此类把各方言重复的控件入口统一为转发到
 * {@link ShellDBColumnControlHelper} 的一行实现，方言模型只需保留真正的差异。
 * <p>
 * 设计页差异通过钩子表达：H2、SQLite 的编辑需要即时标记变更并带出默认类型。
 *
 * @author oyzh
 * @since 2026-12-07
 */
public abstract class ShellDBColumnBase extends DBColumnBase {

    public ShellDBColumnBase(DBDialect dialect) {
        super(dialect);
    }

    /**
     * 设计页编辑后是否标记为已变更
     *
     * @return 是否标记
     */
    protected boolean designMarkChanged() {
        return false;
    }

    /**
     * 设计页空类型时回填的默认类型
     *
     * @return 默认类型，无默认时返回 {@code null}
     */
    protected String defaultColumnType() {
        return null;
    }

    /**
     * 类型选择框是否统一按大写展示，大小写敏感类型可由方言关闭。
     *
     * @return 是否大写展示
     */
    protected boolean upperCaseColumnType() {
        return true;
    }

    /**
     * 长度控件是否带出建议长度
     *
     * @return 是否带出
     */
    protected boolean autoSuggestSize() {
        return true;
    }

    /**
     * 创建名称编辑控件
     *
     * @return 名称编辑控件
     */
    public ClearableTextField getNameControl() {
        return ShellDBColumnControlHelper.nameControl(this, this.designMarkChanged());
    }

    /**
     * 创建注释编辑控件
     *
     * @return 注释编辑控件
     */
    public ClearableTextField getCommentControl() {
        return ShellDBColumnControlHelper.commentControl(this, this.designMarkChanged());
    }

    /**
     * 创建长度编辑控件
     *
     * @return 长度编辑控件
     */
    public NumberTextField getSizeControl() {
        return ShellDBColumnControlHelper.sizeControl(this, null, this.autoSuggestSize(), this.designMarkChanged());
    }

    /**
     * 创建小数位编辑控件
     *
     * @return 小数位编辑控件
     */
    public NumberTextField getDigitsControl() {
        return ShellDBColumnControlHelper.digitsControl(this, null, true, this.designMarkChanged());
    }

    /**
     * 创建类型选择控件
     *
     * @return 类型选择控件
     */
    public DBFiledTypeComboBox getTypeControl() {
        String defaultType = this.defaultColumnType();
        return defaultType == null
                ? ShellDBColumnControlHelper.typeControl(this, this.getDialect())
                : ShellDBColumnControlHelper.typeControl(this, this.getDialect(), defaultType,
                    this.designMarkChanged(), this.upperCaseColumnType());
    }

    /**
     * 创建是否可为空选择控件
     *
     * @return 是否可为空选择控件
     */
    public FXCheckBox getNullableControl() {
        return ShellDBColumnControlHelper.nullableControl(this, this.designMarkChanged());
    }

    /**
     * 创建主键选择控件
     *
     * @return 主键选择控件
     */
    public FXCheckBox getPrimaryKeyControl() {
        return ShellDBColumnControlHelper.primaryKeyControl(this, this.designMarkChanged());
    }
}
