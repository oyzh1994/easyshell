package cn.oyzh.easyshell.fx.zk;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.i18n.I18nSelectAdapter;

import java.util.List;
import java.util.Locale;

/**
 * ZooKeeper 节点创建模式下拉框
 *
 * @author oyzh
 * @since 2025-09-04
 */
public class ShellZKCreateModeComboBox extends FXComboBox<String> implements I18nSelectAdapter<String> {

    @Override
    public List<String> values(Locale locale) {
        this.clearItems();
        this.addItem(ShellI18nHelper.zkModePersistent());
        this.addItem(ShellI18nHelper.zkModeEphemeral());
        this.addItem(ShellI18nHelper.zkModePersistentSequential());
        this.addItem(ShellI18nHelper.zkModeEphemeralSequential());
        this.addItem(ShellI18nHelper.zkModeContainer());
        return this.getItems();
    }
}
