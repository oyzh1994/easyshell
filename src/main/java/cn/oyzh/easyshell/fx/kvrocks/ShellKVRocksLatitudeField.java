package cn.oyzh.easyshell.fx.kvrocks;

import cn.oyzh.fx.plus.gui.text.field.DecimalTextField;
import cn.oyzh.i18n.I18nHelper;

/**
 * KVRocks纬度输入框
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKVRocksLatitudeField extends DecimalTextField {

    @Override
    public void initNode() {
        this.setRequire(true);
        this.setMax(85.05112878);
        this.setMin(-85.05112878);
        this.tipText(I18nHelper.latitude());
        super.initNode();
    }
}
