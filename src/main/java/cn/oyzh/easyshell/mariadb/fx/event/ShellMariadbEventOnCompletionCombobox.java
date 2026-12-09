package cn.oyzh.easyshell.mariadb.fx.event;
import java.util.Locale;

import cn.oyzh.fx.plus.controls.combo.FXComboBox;

/**
 * MariaDB事件完成后保留策略下拉框
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMariadbEventOnCompletionCombobox extends FXComboBox<String> {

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
