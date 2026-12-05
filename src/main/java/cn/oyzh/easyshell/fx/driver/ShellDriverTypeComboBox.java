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

    /**
     * 构造ShellDriverTypeComboBox实例
     */
    public ShellDriverTypeComboBox() {
        this.addItems(ShellJdbcDriverContext.SUPPORTED_TYPES.toArray(String[]::new));
        this.value(ShellJdbcDriverContext.SUPPORTED_TYPES.get(0));
    }
}
