package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

/**
 * 数据库类型下拉框。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDriverTypeComboBox extends FXComboBox<String> {

    public ShellDriverTypeComboBox() {
        this.addItems(ShellJdbcDriverContext.SUPPORTED_DB_TYPES.toArray(String[]::new));
        this.value(ShellJdbcDriverContext.SUPPORTED_DB_TYPES.get(0));
    }
}
