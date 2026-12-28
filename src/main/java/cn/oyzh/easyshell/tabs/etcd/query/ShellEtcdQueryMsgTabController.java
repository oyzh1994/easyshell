package cn.oyzh.easyshell.tabs.etcd.query;

import cn.oyzh.easyshell.query.etcd.ShellEtcdQueryResult;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.gui.text.area.ReadOnlyTextArea;
import javafx.fxml.FXML;

/**
 * etcd查询消息内容组件
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdQueryMsgTabController extends RichTabController {

    /**
     * 消息文本域
     */
    @FXML
    private ReadOnlyTextArea msg;

    /**
     * 初始化消息数据
     *
     * @param result 查询结果
     */
    public void init(ShellEtcdQueryResult result) {
        this.msg.appendLine(result.getContent() == null ? "" : result.getContent());
        if (result.getOutput() != null && !result.getOutput().isEmpty()) {
            this.msg.appendLine(result.getOutput());
        }
        this.msg.appendLine("> " + result.getMessage());
        this.msg.appendLine("> cost: " + result.getCostMs() + " ms");
    }
}