package cn.oyzh.easyshell.h2.check;

import cn.oyzh.easyshell.db.ShellDBCheckControlHelper;
import cn.oyzh.fx.gui.text.field.ClearableTextField;
import cn.oyzh.i18n.I18nHelper;

import java.util.List;

/**
 * H2 表检查设计组件。
 *
 * @since 2026-11-03
 */
public class H2CheckControl extends H2Check {

    /**
     * 创建名称编辑控件
     *
     * @return 名称编辑控件
     */
    public ClearableTextField getNameControl() {
        return ShellDBCheckControlHelper.nameControl(this, true);
    }

    /**
     * 创建子语句编辑控件
     *
     * @return 子语句编辑控件
     */
    public ClearableTextField getClauseControl() {
        return ShellDBCheckControlHelper.clauseControl(this, I18nHelper.pleaseInputContent(), true);
    }

    /**
     * 将检查约束转换为检查约束编辑控件
     *
     * @param check 检查约束
     * @return 检查约束编辑控件
     */
    public static H2CheckControl of(H2Check check) {
        return ShellDBCheckControlHelper.of(check, H2CheckControl::new);
    }

    /**
     * 将检查约束列表转换为检查约束编辑控件列表
     *
     * @param checks 检查约束列表
     * @return 检查约束编辑控件列表
     */
    public static List<H2CheckControl> of(List<H2Check> checks) {
        return ShellDBCheckControlHelper.of(checks, H2CheckControl::new);
    }
}
