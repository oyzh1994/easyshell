package cn.oyzh.easyshell.fx.oceanbase.table;
import java.util.Locale;

import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

/**
 * OceanBase存储引擎下拉框
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellOceanbaseEngineComboBox extends FXComboBox<String> {

    /**
     * 初始化存储引擎列表
     *
     * @param client OceanBase客户端
     */
    public void init(ShellOceanbaseClient client) {
        this.clearItems();
        for (String engine : client.engines()) {
            this.addItem(engine.toUpperCase(Locale.ROOT));
        }
    }

    @Override
    public void select(String engine) {
        if (engine != null) {
            super.select(engine.toUpperCase(Locale.ROOT));
        } else {
            super.clearSelection();
        }
    }

    /**
     * 是否选中InnoDB引擎
     *
     * @return 是否选中InnoDB引擎
     */
    public boolean isInnoDB() {
        return "innoDB".equalsIgnoreCase(this.getSelectedItem());
    }
}
