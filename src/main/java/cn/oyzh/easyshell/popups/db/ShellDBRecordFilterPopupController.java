package cn.oyzh.easyshell.popups.db;

import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.record.DBRecordFilter;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.PopupController;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.PopupAttribute;
import javafx.fxml.FXML;
import javafx.scene.control.TreeItem;
import javafx.stage.WindowEvent;

import java.util.List;
import java.util.function.Supplier;

/**
 * 数据过滤业务
 *
 * @author oyzh
 * @since 2025-11-06
 */
@PopupAttribute(
        value = FXConst.POPUP_PATH + "db/shellDBRecordFilterPopup.fxml"
)
/**
 * DB Record Filter Popup 控制器。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBRecordFilterPopupController extends PopupController {

    /**
     * 表过滤条件表单
     */
    @FXML
    private FXTableView<DBRecordFilter> filterTable;

    /**
     * db表节点
     */
    private TreeItem<?> treeItem;

    /**
     * 字段列表
     */
    private List<? extends DBColumn> columnList;

    /**
     * 过滤条件构造器
     */
    private Supplier<DBRecordFilter> filterSupplier;

    /**
     * 应用
     */
    @FXML
    private void apply() {
        try {
            this.submit(this.filterTable.getItems());
            this.closeWindow();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 关闭
     */
    @FXML
    private void close() {
        this.closeWindow();
    }

    @Override
    public void onWindowShowing(WindowEvent event) {
        super.onWindowShowing(event);
        this.treeItem = this.getProp("item");
        this.filterSupplier = this.getProp("filterSupplier");
        List<? extends DBRecordFilter> filters = this.getProp("filters");
        this.filterTable.setItem((List<DBRecordFilter>) filters);
    }

    @Override
    public void onWindowHidden(WindowEvent event) {
        super.onWindowHidden(event);
        this.columnList = null;
        this.filterSupplier = null;
    }

    /**
     * 添加过滤条件
     */
    @FXML
    private void addFilter() {
        DBRecordFilter filter = this.filterSupplier.get();
        if (this.columnList == null) {
            if (this.treeItem instanceof ShellDBTableTreeItem<?, ?, ?, ?> item) {
                this.columnList = item.columns();
            } else if (this.treeItem instanceof ShellDBViewTreeItem<?, ?, ?, ?> item) {
                this.columnList = item.columns();
            }
        }
        filter.setColumns(this.columnList);
        this.filterTable.addItem(filter);
    }

    /**
     * 删除过滤条件
     */
    @FXML
    private void deleteFilter() {
        try {
            DBRecordFilter filter = this.filterTable.getSelectedItem();
            if (filter != null) {
                this.filterTable.getItems().remove(filter);
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }
}
