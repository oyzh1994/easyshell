package cn.oyzh.easyshell.fx.garnet;

import cn.oyzh.easyshell.garnet.ShellGarnetKeyType;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.i18n.I18nSelectAdapter;

import java.util.List;
import java.util.Locale;

/**
 * garnet 键类型下拉框
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellGarnetKeyTypeComboBox extends FXComboBox<String> implements I18nSelectAdapter<String> {

    /**
     * 获取类型
     *
     * @return 键类型
     */
    public ShellGarnetKeyType getType() {
        String type = this.getValue();
        if (type != null) {
            return ShellGarnetKeyType.valueOf(type.substring(0, type.indexOf("(")));
        }
        return null;
    }

    /**
     * 选择类型
     *
     * @param type 类型
     */
    public void select(ShellGarnetKeyType type) {
        if (type != null) {
            this.select(type.ordinal());
        }
    }

    @Override
    public List<String> values(Locale locale) {
        this.clearItems();
        // Garnet 不支持 Stream 和 JSON 键类型，不展示不可用选项
        for (ShellGarnetKeyType value : ShellGarnetKeyType.values()) {
            if (value == ShellGarnetKeyType.STREAM || value == ShellGarnetKeyType.JSON) {
                continue;
            }
            this.getItems().add(value.name());
        }
        this.getItems().add("HYPERLOGLOG");
        this.getItems().add("COORDINATE");
        this.getItems().add("BITMAP");
        return this.getItems();
    }
}
