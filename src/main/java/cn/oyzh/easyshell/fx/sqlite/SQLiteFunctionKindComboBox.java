package cn.oyzh.easyshell.fx.sqlite;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.sqlite.object.SQLiteFunction;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import javafx.util.StringConverter;

/**
 * SQLite 函数设计类型下拉框。
 *
 * @since 2026-11-03
 *
 * @author oyzh
 */
public class SQLiteFunctionKindComboBox extends FXComboBox<String> {

    {
        this.addItem(SQLiteFunction.KIND_SQL_EXPRESSION);
        this.addItem(SQLiteFunction.KIND_TABLE_VIEW);
        this.addItem(SQLiteFunction.KIND_GENERATED_COLUMN);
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
                    case SQLiteFunction.KIND_SQL_EXPRESSION ->
                            ShellI18nHelper.shellSqliteFunctionKindExpression();
                    case SQLiteFunction.KIND_TABLE_VIEW ->
                            ShellI18nHelper.shellSqliteFunctionKindTableView();
                    case SQLiteFunction.KIND_GENERATED_COLUMN ->
                            ShellI18nHelper.shellSqliteFunctionKindGeneratedColumn();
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
