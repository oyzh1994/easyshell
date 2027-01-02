package cn.oyzh.easyshell.fx.resp;

import cn.oyzh.easyshell.resp.ShellRespKeyType;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.i18n.I18nSelectAdapter;

import java.util.List;
import java.util.Locale;

/**
 * resp 键类型下拉框
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespKeyTypeComboBox extends FXComboBox<String> implements I18nSelectAdapter<String> {

    /**
     * 获取类型
     *
     * @return 键类型
     */
    public ShellRespKeyType getType() {
        String type = this.getValue();
        if (type != null) {
            try {
                return ShellRespKeyType.valueOf(type);
            } catch (Exception ignore) {
            }
        }
        return null;
    }

    /**
     * 选择类型
     *
     * @param type 类型
     */
    public void select(ShellRespKeyType type) {
        if (type != null) {
            int index = this.getItems().indexOf(type.name());
            if (index >= 0) {
                this.select(index);
            }
        }
    }

    @Override
    public List<String> values(Locale locale) {
        this.clearItems();
        for (ShellRespKeyType value : ShellRespKeyType.values()) {
            this.getItems().add(value.name());
        }
        this.getItems().add("HYPERLOGLOG");
        this.getItems().add("COORDINATE");
        this.getItems().add("BITMAP");
        return this.getItems();
    }
}
