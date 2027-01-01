package cn.oyzh.easyshell.fx.tendis;

import cn.oyzh.fx.plus.gui.text.field.DecimalTextField;
import cn.oyzh.i18n.I18nHelper;

/**
 * Tendis纬度输入框
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTendisLatitudeField extends DecimalTextField {

    @Override
    public void initNode() {
        this.setRequire(true);
        this.setMax(85.05112878);
        this.setMin(-85.05112878);
        this.tipText(I18nHelper.latitude());
        super.initNode();
    }
}
