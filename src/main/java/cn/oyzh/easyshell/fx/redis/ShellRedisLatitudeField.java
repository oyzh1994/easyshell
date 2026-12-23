package cn.oyzh.easyshell.fx.redis;

import cn.oyzh.fx.plus.gui.text.field.DecimalTextField;
import cn.oyzh.i18n.I18nHelper;

/**
 * Redis纬度输入框
 *
 * @author oyzh
 * @since 2025-09-01
 */
public class ShellRedisLatitudeField extends DecimalTextField {

    @Override
    public void initNode() {
        this.setRequire(true);
        this.setMax(85.05112878);
        this.setMin(-85.05112878);
        this.setTipText(I18nHelper.latitude());
        super.initNode();
    }
}
