package cn.oyzh.easyshell.fx.db.event;

import java.util.Locale;

import cn.oyzh.fx.plus.controls.combo.FXComboBox;

/**
 * 事件间隔类型公共下拉框（MySQL/MariaDB 共用）。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class ShellDBEventIntervalTypeCombobox extends FXComboBox<String> {

    {
        this.addItem("YEAR");
        this.addItem("QUARTER");
        this.addItem("MONTH");
        this.addItem("DAY");
        this.addItem("HOUR");
        this.addItem("MINUTE");
        this.addItem("WEEK");
        this.addItem("SECOND");
        this.addItem("YEAR_MONTH");
        this.addItem("DAY_HOUR");
        this.addItem("DAY_MINUTE");
        this.addItem("DAY_SECOND");
        this.addItem("HOUR_MINUTE");
        this.addItem("HOUR_SECOND");
        this.addItem("MINUTE_SECOND");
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
