package cn.oyzh.easyshell.fx.oceanbase.routine;
import java.util.Locale;

import cn.oyzh.easyshell.util.db.ShellRoutineCharacteristicUtil;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

/**
 * OceanBase存储程序特性下拉框
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellOceanbaseCharacteristicCombobox extends FXComboBox<String> {

    {
        ShellRoutineCharacteristicUtil.ITEMS.forEach(this::addItem);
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
