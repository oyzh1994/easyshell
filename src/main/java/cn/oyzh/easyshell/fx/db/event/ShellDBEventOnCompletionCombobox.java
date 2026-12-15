package cn.oyzh.easyshell.fx.db.event;

import java.util.Locale;

import cn.oyzh.fx.plus.controls.combo.FXComboBox;

/**
 * 事件完成后保留策略公共下拉框（MySQL/MariaDB 共用）。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class ShellDBEventOnCompletionCombobox extends FXComboBox<String> {

    {
        this.addItem("PRESERVE");
        this.addItem("NOT PRESERVE");
    }

    @Override
    public void select(String val) {
        if (val != null) {
            super.select(val.toUpperCase(Locale.ROOT));
        } else {
            super.clearSelection();
        }
    }
}
