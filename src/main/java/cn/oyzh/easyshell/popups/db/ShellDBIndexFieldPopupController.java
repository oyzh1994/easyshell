package cn.oyzh.easyshell.popups.db;

import cn.oyzh.easyshell.fx.db.ShellDBIndexColumnListView;
import cn.oyzh.fx.db.DBIndex;
import cn.oyzh.fx.db.DBIndexColumn;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.PopupController;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.flex.FlexUtil;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.ListViewUtil;
import cn.oyzh.fx.plus.window.PopupAttribute;
import javafx.fxml.FXML;
import javafx.stage.WindowEvent;

import java.util.Collection;
import java.util.List;

/**
 * 索引字段选择弹窗业务
 *
 * @author oyzh
 * @since 2025-11-06
 */
@PopupAttribute(
        value = FXConst.POPUP_PATH + "db/shellDBIndexFieldPopup.fxml"
)
public class ShellDBIndexFieldPopupController extends PopupController {

    /**
     * 提交事件
     */
    private Runnable onSubmit;

    /**
     * 值组件
     */
    @FXML
    private ShellDBIndexColumnListView listView;

    /**
     * 字段名称标签
     */
    @FXML
    private FXLabel nameLabel;

    /**
     * 前缀长度标签
     */
    @FXML
    private FXLabel subPartLabel;

    /**
     * 提交
     */
    @FXML
    private void submit() {
        try {
            if (this.onSubmit != null) {
                this.onSubmit.run();
            }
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

    /**
     * 添加行
     */
    @FXML
    private void addRow() {
        this.listView.addColumn(new DBIndexColumn());
        this.listView.selectLast();
    }

    /**
     * 删除行
     */
    @FXML
    private void deleteRow() {
        this.listView.removeSelectedItem();
    }

    /**
     * 上移行
     */
    @FXML
    private void moveUpRow() {
        ListViewUtil.moveUp(this.listView);
    }

    /**
     * 下移行
     */
    @FXML
    private void moveDownRow() {
        ListViewUtil.moveDown(this.listView);
    }

    @Override
    public void onWindowShowing(WindowEvent event) {
        super.onWindowShowing(event);
        this.onSubmit = this.getProp("onSubmit");
        DBIndex dbIndex = this.getProp("dbIndex");
        List<? extends DBColumn> columnList = this.getProp("columnList");
        if (dbIndex != null) {
            // 常规模式：索引对象携带字段及前缀长度等扩展属性
            this.listView.init(dbIndex, columnList);
        } else {
            // 名称模式：H2/SQLite 等索引字段仅为名称，无前缀长度等扩展属性
            Collection<String> columns = this.getProp("columns");
            this.listView.init(columns, columnList);
        }
        // 不支持前缀长度时隐藏对应表头，名称表头占满整行
        if (!this.listView.supportSubPart()) {
            this.subPartLabel.setVisible(false);
            this.subPartLabel.setManaged(false);
            FlexUtil.flexWidth(this.nameLabel, "100%");
        }
    }
}
