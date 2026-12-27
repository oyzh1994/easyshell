package cn.oyzh.easyshell.fx.zk;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.i18n.I18nSelectAdapter;
import cn.oyzh.fx.plus.node.NodeManager;

import java.util.List;
import java.util.Locale;

/**
 * ZooKeeper 认证类型下拉框
 *
 * @author oyzh
 * @since 2025-09-04
 */
public class ShellZKAuthTypeComboBox extends FXComboBox<String> implements I18nSelectAdapter<String> {

    {
        NodeManager.init(this);
    }

    @Override
    public List<String> values(Locale locale) {
        this.clearItems();
        this.addItem(ShellI18nHelper.zkAuthPlain());
        this.addItem(ShellI18nHelper.zkAuthExisting());
        return this.getItems();
    }
}
