package cn.oyzh.easyshell.tabs.dragonfly.key;

import cn.oyzh.common.util.BooleanUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.fx.ShellDataEditor;
import cn.oyzh.easyshell.dragonfly.key.ShellDragonflyKeyRow;
import cn.oyzh.easyshell.dragonfly.key.ShellDragonflyStreamValue;
import cn.oyzh.easyshell.trees.dragonfly.key.ShellDragonflyStreamKeyTreeItem;
import cn.oyzh.easyshell.util.dragonfly.ShellDragonflyViewFactory;
import cn.oyzh.fx.plus.gui.svg.label.ExpandListSVGLabel;
import cn.oyzh.fx.plus.gui.text.field.ReadOnlyTextField;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.node.NodeGroupUtil;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;

import java.util.List;
import java.util.stream.Collectors;

/**
 * stream键tab内容组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyStreamKeyController extends ShellDragonflyRowKeyController<ShellDragonflyStreamKeyTreeItem, ShellDragonflyStreamValue.DragonflyStreamRow> {

    /**
     * 消息id
     */
    @FXML
    private ReadOnlyTextField streamID;

    /**
     * 数据
     */
    @FXML
    private ShellDataEditor nodeData;

    /**
     * 展开列表面板
     */
    @FXML
    private ExpandListSVGLabel expandPane;

    @Override
    protected void initKey() {
        // 初始化表单
        this.initTable();
        // 显示首页
        this.firstPage();
    }

    @Override
    protected List<ShellDragonflyStreamValue.DragonflyStreamRow> getRows() {
        List<ShellDragonflyStreamValue.DragonflyStreamRow> rows = this.treeItem.rows();
        String filterKW = this.filter.getText();
        if (StringUtil.isNotEmpty(filterKW)) {
            rows = rows.parallelStream()
                    .filter(r -> StringUtil.containsIgnoreCase(r.getValue(), filterKW) ||
                            StringUtil.containsIgnoreCase(String.valueOf(r.getId()), filterKW))
                    .collect(Collectors.toList());
        }
        return rows;
    }

    @FXML
    @Override
    protected void addRow() {
        StageAdapter adapter = ShellDragonflyViewFactory.streamMessageAdd(this.treeItem);
        // 操作成功
        if (adapter != null && BooleanUtil.isTrue(adapter.getProp("result"))) {
            this.firstPage();
            // 刷新内存占用
            this.treeItem.flushMemoryUsage();
        }
    }

    @Override
    protected void initRow(ShellDragonflyStreamValue.DragonflyStreamRow row) {
        super.initRow(row);
        if (row == null) {
            this.nodeData.clear();
            this.nodeData.disable();
            this.streamID.clear();
            this.streamID.disable();
        } else {
            this.streamID.text(row.getId());
            this.streamID.enable();
            this.nodeData.enable();
        }
    }

    @FXML
    @Override
    protected void copyRow() {
        if (this.treeItem.isSelectRow()) {
            String builder = ShellI18nHelper.label(I18nHelper.keyName(), this.treeItem.key()) + System.lineSeparator() +
                    ShellI18nHelper.label(I18nHelper.messageId(), this.treeItem.currentRow().getId()) + System.lineSeparator() +
                    ShellI18nHelper.label(I18nHelper.content(), this.treeItem.currentRow().getValue());
            ClipboardUtil.setStringAndTip(builder);
        }
    }

    @Override
    protected void firstShowData() {
        ShellDragonflyStreamValue.DragonflyStreamRow row = this.treeItem.rawValue();
        if (row != null) {
            this.nodeData.showData(row.getValue());
            this.nodeData.forgetHistory();
        }
    }

    @FXML
    @Override
    protected void deleteRow() {
        if (!this.treeItem.isSelectRow()) {
            return;
        }
        ShellDragonflyKeyRow row = this.treeItem.currentRow();
        if (!MessageBox.confirm(ShellI18nHelper.confirmDeleteMessage(row.getValue()), this.getWindow())) {
            return;
        }
        if (!this.treeItem.deleteRow()) {
            return;
        }
        // 移除
        if (this.listTable.getItemSize() > 1) {
            this.listTable.removeItem(row);
        } else {// 刷新
            this.firstPage();
        }
        // 刷新内存占用
        this.treeItem.flushMemoryUsage();
    }

    @Override
    protected void clearRow() {
        this.nodeData.clear();
        this.nodeData.disable();
    }

    /**
     * 展开或收起消息列表
     */
    @FXML
    private void expendList() {
        if (this.expandPane.isCollapse()) {
            NodeGroupUtil.disappear(this.getTab(), "stream_list");
            this.nodeData.setFlexHeight("100% - 87");
            this.expandPane.expand();
        } else {
            NodeGroupUtil.display(this.getTab(), "stream_list");
            this.nodeData.setFlexHeight("100% - 410");
            this.expandPane.collapse();
        }
    }

    //    /**
//     * stream消息添加事件
//     *
//     * @param msg 消息
//     */
//    @EventSubscribe
//    private void onStreamMessageAdded(ShellDragonflyStreamMessageAddedEvent msg) {
//        if (this.treeItem == msg.data()) {
//            this.firstPage();
//            // 刷新内存占用
//            this.treeItem.flushMemoryUsage();
//        }
//    }

//    @Override
//    public void destroy() {
//        this.nodeData.destroy();
//        super.destroy();
//    }
}
