package cn.oyzh.easyshell.fx.oceanbase.view;
import java.util.Locale;

import cn.oyzh.fx.plus.controls.combo.FXComboBox;

/**
 * db视图算法下拉框
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellOceanbaseViewAlgorithmComboBox extends FXComboBox<String> {

    {
        this.addItem("UNDEFINED");
        this.addItem("MERGE");
        this.addItem("TEMPTABLE");
    }

    @Override
    public void select(String obj) {
        if (obj != null) {
            super.select(obj.toUpperCase(Locale.ROOT));
        } else {
            super.clearSelection();
        }
    }
}
