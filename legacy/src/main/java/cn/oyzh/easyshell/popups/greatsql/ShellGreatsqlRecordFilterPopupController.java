// 已停用：对应弹窗已统一到 cn.oyzh.easyshell.popups.db 下的 ShellDB 弹窗控制器，原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.popups.greatsql;
//
//import cn.oyzh.easyshell.greatsql.object.GreatsqlColumn;
//import cn.oyzh.easyshell.greatsql.object.GreatsqlRecordFilter;
//import cn.oyzh.easyshell.trees.greatsql.table.ShellGreatsqlTableTreeItem;
//import cn.oyzh.easyshell.trees.greatsql.view.ShellGreatsqlViewTreeItem;
//import cn.oyzh.fx.plus.FXConst;
//import cn.oyzh.fx.plus.controller.PopupController;
//import cn.oyzh.fx.plus.controls.table.FXTableView;
//import cn.oyzh.fx.plus.information.MessageBox;
//import cn.oyzh.fx.plus.window.PopupAttribute;
//import javafx.fxml.FXML;
//import javafx.scene.control.TreeItem;
//import javafx.stage.WindowEvent;
//
//import java.util.List;
//
///**
// * 数据过滤业务
// *
// * @author oyzh
// * @since 2025-11-06
// */
//@PopupAttribute(
//        value = FXConst.POPUP_PATH + "greatsql/shellGreatsqlRecordFilterPopup.fxml"
//)
//public class ShellGreatsqlRecordFilterPopupController extends PopupController {
//
//    /**
//     * 表过滤条件表单
//     */
//    @FXML
//    private FXTableView<GreatsqlRecordFilter> filterTable;
//
//    /**
//     * db表节点
//     */
//    private TreeItem<?> treeItem;
//
//    /**
//     * 字段列表
//     */
//    private List<GreatsqlColumn> columnList;
//
//    /**
//     * 应用
//     */
//    @FXML
//    private void apply() {
//        try {
//            this.submit(this.filterTable.getItems());
//            this.closeWindow();
//        } catch (Exception ex) {
//            MessageBox.exception(ex, this.getWindow());
//        }
//    }
//
//    /**
//     * 关闭
//     */
//    @FXML
//    private void close() {
//        this.closeWindow();
//    }
//
//    @Override
//    protected void bindListeners() {
//        super.bindListeners();
//    }
//
//    @Override
//    public void onWindowShowing(WindowEvent event) {
//        super.onWindowShowing(event);
//        this.treeItem = this.getProp("item");
//        List<GreatsqlRecordFilter> filters = this.getProp("filters");
//        this.filterTable.setItem(filters);
//    }
//
//    @Override
//    public void onWindowHidden(WindowEvent event) {
//        super.onWindowHidden(event);
//        this.columnList = null;
//    }
//
//    /**
//     * 添加过滤条件
//     */
//    @FXML
//    private void addFilter() {
//        GreatsqlRecordFilter filter = new GreatsqlRecordFilter();
//        if (this.columnList == null) {
//            if (this.treeItem instanceof ShellGreatsqlTableTreeItem item) {
//                this.columnList = item.columns();
//            } else if (this.treeItem instanceof ShellGreatsqlViewTreeItem item) {
//                this.columnList = item.columns();
//            }
//        }
//        filter.setColumns(this.columnList);
//        this.filterTable.addItem(filter);
//    }
//
//    /**
//     * 删除过滤条件
//     */
//    @FXML
//    private void deleteFilter() {
//        try {
//            GreatsqlRecordFilter filter = this.filterTable.getSelectedItem();
//            if (filter != null) {
//                this.filterTable.getItems().remove(filter);
//            }
//        } catch (Exception ex) {
//            MessageBox.exception(ex, this.getWindow());
//        }
//    }
//}
