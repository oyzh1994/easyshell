package cn.oyzh.easyshell.fx.kvrocks;

import cn.oyzh.fx.plus.gui.text.field.DecimalTextField;
import cn.oyzh.i18n.I18nHelper;

/**
 * KVRocks经度输入框
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKVRocksLongitudeField extends DecimalTextField {

    @Override
    public void initNode() {
        this.setMax(180D);
        this.setMin(-180D);
        this.setRequire(true);
        this.tipText(I18nHelper.longitude());
        super.initNode();
    }
}
