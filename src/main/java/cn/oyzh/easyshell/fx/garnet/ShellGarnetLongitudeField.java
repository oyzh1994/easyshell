package cn.oyzh.easyshell.fx.garnet;

import cn.oyzh.fx.plus.gui.text.field.DecimalTextField;
import cn.oyzh.i18n.I18nHelper;

/**
 * Garnet经度输入框
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellGarnetLongitudeField extends DecimalTextField {

    @Override
    public void initNode() {
        this.setMax(180D);
        this.setMin(-180D);
        this.setRequire(true);
        this.tipText(I18nHelper.longitude());
        super.initNode();
    }
}
