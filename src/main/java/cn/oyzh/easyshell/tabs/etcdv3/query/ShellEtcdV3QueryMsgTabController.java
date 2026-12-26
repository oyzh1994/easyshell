package cn.oyzh.easyshell.tabs.etcdv3.query;

import cn.oyzh.easyshell.query.etcdv3.ShellEtcdV3QueryResult;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.gui.text.area.ReadOnlyTextArea;
import javafx.fxml.FXML;

/**
 * etcdv3查询消息内容组件
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3QueryMsgTabController extends RichTabController {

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
    public void init(ShellEtcdV3QueryResult result) {
        this.msg.appendLine(result.getContent() == null ? "" : result.getContent());
        if (result.getOutput() != null && !result.getOutput().isEmpty()) {
            this.msg.appendLine(result.getOutput());
        }
        this.msg.appendLine("> " + result.getMessage());
        this.msg.appendLine("> cost: " + result.getCostMs() + " ms");
    }
}