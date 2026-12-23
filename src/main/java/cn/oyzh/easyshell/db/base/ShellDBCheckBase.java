package cn.oyzh.easyshell.db.base;

import cn.oyzh.easyshell.db.ShellDBCheckControlHelper;
import cn.oyzh.fx.db.check.DBCheckBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.i18n.I18nHelper;

/**
 * 检查约束模型公共基类
 * <p>
 * 检查约束设计页通过 FXML 的 {@code valueName} 反射调用模型实例的控件入口，
 * 因此控件方法落在模型上。各方言重复的入口统一转发到
 * {@link ShellDBCheckControlHelper}。
 *
 * @author oyzh
 * @since 2026-12-07
 */
public abstract class ShellDBCheckBase extends DBCheckBase {

    public ShellDBCheckBase(DBDialect dialect) {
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
     * 创建名称编辑控件
     *
     * @return 名称编辑控件
     */
    public ClearableTextField getNameControl() {
        return ShellDBCheckControlHelper.nameControl(this, this.designMarkChanged());
    }

    /**
     * 创建约束条件编辑控件
     *
     * @return 约束条件编辑控件
     */
    public ClearableTextField getClauseControl() {
        return ShellDBCheckControlHelper.clauseControl(this, I18nHelper.pleaseInputContent(), this.designMarkChanged());
    }
}
