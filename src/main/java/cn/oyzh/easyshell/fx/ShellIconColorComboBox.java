package cn.oyzh.easyshell.fx;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

/**
 * 图标颜色模式
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class ShellIconColorComboBox extends FXComboBox<String> {

    @Override
    public void initNode() {
        this.addItem(ShellI18nHelper.iconColorMonochrome());
        this.addItem(ShellI18nHelper.iconColorColorful());
        super.initNode();
    }
}
