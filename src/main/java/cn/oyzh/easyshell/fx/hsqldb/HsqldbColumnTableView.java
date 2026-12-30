package cn.oyzh.easyshell.fx.hsqldb;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.hsqldb.object.HsqldbColumn;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import cn.oyzh.i18n.I18nHelper;
import javafx.beans.property.SimpleObjectProperty;

/**
 * Hsqldb 字段表格。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class HsqldbColumnTableView extends FXTableView<HsqldbColumn> {

    @Override
    public void initNode() {
        this.getColumns().clear();
        this.getColumns().add(this.column(I18nHelper.name(), column -> column.getName()));
        this.getColumns().add(this.column(I18nHelper.type(), column -> column.getType()));
        this.getColumns().add(this.column(ShellI18nHelper.shellHsqldbNotNull(),
                column -> !column.isNullable()));
        this.getColumns().add(this.column(I18nHelper.primaryKey(), column -> column.isPrimaryKey()));
        this.getColumns().add(this.column(I18nHelper.autoIncrement(), column -> column.isAutoIncrement()));
        this.getColumns().add(this.column(I18nHelper.defaultValue(), column -> column.getDefaultValue()));
        this.getColumns().add(this.column(I18nHelper.hidden(), column -> column.isHidden()));
        super.initNode();
    }

    /**
     * 获取列
     *
     * @param title 参数
     * @param getter 参数
     * @return 处理结果
     */
    private FXTableColumn<HsqldbColumn, Object> column(String title, java.util.function.Function<HsqldbColumn, Object> getter) {
        FXTableColumn<HsqldbColumn, Object> column = new FXTableColumn<>(title);
        column.setCellValueFactory(param -> new SimpleObjectProperty<>(getter.apply(param.getValue())));
        return column;
    }
}
