package cn.oyzh.easyshell.fx.tendis;

import cn.oyzh.fx.plus.gui.text.field.DecimalTextField;
import cn.oyzh.i18n.I18nHelper;

/**
 * Tendis经度输入框
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTendisLongitudeField extends DecimalTextField {

    @Override
    public void initNode() {
        this.setMax(180D);
        this.setMin(-180D);
        this.setRequire(true);
        this.tipText(I18nHelper.longitude());
        super.initNode();
    }
}
