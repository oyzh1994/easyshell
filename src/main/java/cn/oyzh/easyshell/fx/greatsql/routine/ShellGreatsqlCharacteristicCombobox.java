package cn.oyzh.easyshell.fx.greatsql.routine;
import java.util.Locale;

import cn.oyzh.easyshell.util.db.ShellRoutineCharacteristicUtil;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

/**
 * GreatSQL存储程序特性下拉框
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellGreatsqlCharacteristicCombobox extends FXComboBox<String> {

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
