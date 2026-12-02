package cn.oyzh.easyshell.fx.db;

import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.util.StringConverter;

/**
 * 数据库字段种类下拉框
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBColumnKindComboBox extends FXComboBox<String> {

    /**
     * 普通字段
     */
    public static final String KIND_NORMAL = "NORMAL";

    /**
     * 生成字段
     */
    public static final String KIND_GENERATED = "GENERATED";

    {
        this.addItem(KIND_NORMAL);
        this.addItem(KIND_GENERATED);
    }

    @Override
    public void initNode() {
        this.setConverter(new StringConverter<>() {
            @Override
            public String toString(String value) {
                if (value == null) {
                    return "";
                }
                return switch (value) {
                    case KIND_NORMAL -> I18nResourceBundle.i18nString("shell.sqlite.column.kind.normal");
                    case KIND_GENERATED -> I18nResourceBundle.i18nString("shell.sqlite.column.kind.generated");
                    default -> value;
                };
            }

            @Override
            public String fromString(String value) {
                return value;
            }
        });
        super.initNode();
    }
}
