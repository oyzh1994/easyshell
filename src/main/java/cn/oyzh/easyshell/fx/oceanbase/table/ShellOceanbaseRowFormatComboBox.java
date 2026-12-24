package cn.oyzh.easyshell.fx.oceanbase.table;
import java.util.Locale;

import cn.oyzh.fx.plus.controls.combo.FXComboBox;

/**
 * 行格式下拉框
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellOceanbaseRowFormatComboBox extends FXComboBox<String> {

    @Override
    public void select(String rowFormat) {
        if (rowFormat != null) {
            super.select(rowFormat.toUpperCase(Locale.ROOT));
        } else {
            super.clearSelection();
        }
    }

    @Override
    public void initNode() {
        this.addItem("COMPACT");
        this.addItem("COMPRESSED");
        this.addItem("DEFAULT");
        this.addItem("DYNAMIC");
        this.addItem("FIXED");
        this.addItem("REDUNDANT");
        super.initNode();
    }
}
