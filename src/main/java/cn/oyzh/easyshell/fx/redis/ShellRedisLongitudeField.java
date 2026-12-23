package cn.oyzh.easyshell.fx.redis;

import cn.oyzh.fx.plus.gui.text.field.DecimalTextField;
import cn.oyzh.i18n.I18nHelper;

/**
 * Redis经度输入框
 *
 * @author oyzh
 * @since 2025-09-01
 */
public class ShellRedisLongitudeField extends DecimalTextField {

    @Override
    public void initNode() {
        this.setMax(180D);
        this.setMin(-180D);
        this.setRequire(true);
        this.setTipText(I18nHelper.longitude());
        super.initNode();
    }
}
