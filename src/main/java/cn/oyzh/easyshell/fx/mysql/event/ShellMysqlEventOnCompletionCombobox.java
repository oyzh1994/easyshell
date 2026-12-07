package cn.oyzh.easyshell.fx.mysql.event;
import java.util.Locale;

import cn.oyzh.fx.plus.controls.combo.FXComboBox;

/**
 * MySQL事件完成后保留策略下拉框
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMysqlEventOnCompletionCombobox extends FXComboBox<String> {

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
