package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.fx.plus.controls.combo.FXComboBox;

/**
 * 驱动管理页的标签过滤下拉框。
 *
 * @author oyzh
 * @since 2026-12-17
 */
public class ShellDriverTagFilterComboBox extends FXComboBox<ShellDriverTagFilter> {

    /**
     * 构造ShellDriverTagFilterComboBox实例
     */
    public ShellDriverTagFilterComboBox() {
        this.addItems(ShellDriverTagFilter.values());
    }
}
