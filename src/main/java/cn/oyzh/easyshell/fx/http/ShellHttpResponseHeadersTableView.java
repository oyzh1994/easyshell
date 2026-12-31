package cn.oyzh.easyshell.fx.http;

import cn.oyzh.easyshell.http.ShellHttpKeyValue;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.TextFieldTableCell;

/**
 * HTTP 响应头表格。
 *
 * @author oyzh
 * @since 2026-11-08
 */
public class ShellHttpResponseHeadersTableView extends FXTableView<ShellHttpKeyValue> {

    @Override
    public void initNode() {
        super.initNode();
        TableViewUtil.copyCellDataOnDoubleClicked(this);

        FXTableColumn<ShellHttpKeyValue, String> name = new FXTableColumn<>();
        name.text(I18nHelper.key());
        name.setPrefWidth(240);
        name.sortable(false);
        name.cellValueFactory(cell -> cell.getValue().keyProperty());
        name.cellFactory(TextFieldTableCell.forTableColumn());

        FXTableColumn<ShellHttpKeyValue, String> value = new FXTableColumn<>();
        value.text(I18nHelper.value());
        value.setPrefWidth(600);
        value.sortable(false);
        value.cellValueFactory(cell -> cell.getValue().valueProperty());
        value.cellFactory(TextFieldTableCell.forTableColumn());

        this.getColumns().setAll(java.util.List.of(name, value));
        this.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        this.setFixedCellSize(28);
        this.setEditable(false);
    }
}
