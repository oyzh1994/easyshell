package cn.oyzh.easyshell.tabs.oceanbase.view;

import cn.oyzh.easyshell.db.view.ShellViewTarget;
import cn.oyzh.fx.db.ui.DBSecurityTypeComboBox;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseView;
import cn.oyzh.easyshell.tabs.db.view.ShellDBViewAdvanced;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.text.field.FXTextField;
import javafx.fxml.FXML;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;

/**
 * OceanBase 视图高级特性面板
 * <p>
 * 方言面板保留在 tabs/oceanbase/view，公共视图设计页按方言动态加载。
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class ShellOceanbaseViewAdvancedController implements ShellDBViewAdvanced {

    /**
     * 定义者
     */
    @FXML
    private FXTextField definer;

    /**
     * 算法
     */
    @FXML
    private FXComboBox<String> algorithm;

    /**
     * 安全性
     */
    @FXML
    private DBSecurityTypeComboBox securityType;

    /**
     * 检查选项
     */
    @FXML
    private FXComboBox<String> checkOption;

    @Override
    public void init(ShellViewTarget<?> target, DBView view, boolean newData) {
        this.securityType.init(target.getDialect());
        if (newData) {
            this.algorithm.selectFirst();
            this.checkOption.selectFirst();
            this.securityType.selectFirst();
            this.definer.text("`root`@`%`");
            return;
        }
        if (view instanceof OceanbaseView oceanbase) {
            this.definer.text(oceanbase.getDefiner());
            this.algorithm.select(oceanbase.getAlgorithm());
            this.checkOption.select(oceanbase.getCheckOption());
        }
        this.securityType.select(view.getSecurityType());
    }

    @Override
    public void apply(DBView view) {
        String definer = this.definer.getTextTrim();
        String algorithm = this.algorithm.getSelectedItem();
        String checkOption = this.checkOption.getSelectedItem();
        String securityType = this.securityType.getSelectedItem();
        if (view instanceof OceanbaseView oceanbase) {
            oceanbase.setDefiner(definer);
            oceanbase.setAlgorithm(algorithm);
            oceanbase.setCheckOption(checkOption);
        }
        view.setSecurityType(securityType);
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        DBStatusListenerManager.bindListener(this.definer, listener);
        DBStatusListenerManager.bindListener(this.algorithm, listener);
        DBStatusListenerManager.bindListener(this.checkOption, listener);
        DBStatusListenerManager.bindListener(this.securityType, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        DBStatusListenerManager.unbindListener(this.definer, listener);
        DBStatusListenerManager.unbindListener(this.algorithm, listener);
        DBStatusListenerManager.unbindListener(this.checkOption, listener);
        DBStatusListenerManager.unbindListener(this.securityType, listener);
    }
}
