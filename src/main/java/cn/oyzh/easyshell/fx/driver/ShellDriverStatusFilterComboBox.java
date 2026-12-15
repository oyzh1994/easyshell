package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.fx.plus.controls.combo.FXComboBox;

/**
 * 驱动管理页的状态过滤下拉框。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class ShellDriverStatusFilterComboBox extends FXComboBox<ShellDriverStatusFilter> {

    /**
     * 构造ShellDriverStatusFilterComboBox实例
     */
    public ShellDriverStatusFilterComboBox() {
        this.addItems(ShellDriverStatusFilter.values());
    }
}
