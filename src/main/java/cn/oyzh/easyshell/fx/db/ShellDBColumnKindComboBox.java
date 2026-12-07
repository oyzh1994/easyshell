package cn.oyzh.easyshell.fx.db;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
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
                    case DBColumn.KIND_NORMAL -> ShellI18nHelper.shellSqliteColumnKindNormal();
                    case DBColumn.KIND_GENERATED -> ShellI18nHelper.shellSqliteColumnKindGenerated();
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
