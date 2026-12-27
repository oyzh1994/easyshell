package cn.oyzh.easyshell.fx.zk;

import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.i18n.I18nSelectAdapter;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.i18n.I18nHelper;

import java.util.List;
import java.util.Locale;

/**
 * ZooKeeper ACL 类型下拉框(简化版)
 *
 * @author oyzh
 * @since 2025-09-04
 */
public class ShellZKACLType2ComboBox extends FXComboBox<String> implements I18nSelectAdapter<String> {

    @Override
    public List<String> values(Locale locale) {
        this.clearItems();
        this.addItem(ShellI18nHelper.zkAclWorld());
        this.addItem(ShellI18nHelper.zkDigestAuth());
        this.addItem("IP");
        return this.getItems();
    }
}
