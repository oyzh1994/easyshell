package cn.oyzh.easyshell.fx.db;

import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.util.StringConverter;

/**
 * 数据库字段种类下拉框
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class ShellDBColumnKindComboBox extends FXComboBox<String> {

    {
        this.addItem(DBColumn.KIND_NORMAL);
        this.addItem(DBColumn.KIND_GENERATED);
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
                    case DBColumn.KIND_NORMAL -> I18nResourceBundle.i18nString("shell.sqlite.column.kind.normal");
                    case DBColumn.KIND_GENERATED -> I18nResourceBundle.i18nString("shell.sqlite.column.kind.generated");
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
