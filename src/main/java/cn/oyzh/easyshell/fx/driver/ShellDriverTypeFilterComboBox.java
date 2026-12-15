package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.fx.plus.controls.combo.FXComboBox;

/**
 * 驱动管理页的类型过滤下拉框。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class ShellDriverTypeFilterComboBox extends FXComboBox<ShellDriverTypeFilter> {

    /**
     * 构造ShellDriverTypeFilterComboBox实例
     */
    public ShellDriverTypeFilterComboBox() {
        this.addItems(ShellDriverTypeFilter.values());
    }
}
