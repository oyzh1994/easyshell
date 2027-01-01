package cn.oyzh.easyshell.tabs.memcached.query;

import cn.oyzh.easyshell.query.memcached.ShellMemcachedQueryResult;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.gui.text.area.ReadOnlyTextArea;
import javafx.fxml.FXML;

/**
 * memcached查询消息内容组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedQueryMsgTabController extends RichTabController {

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
    public void init(ShellMemcachedQueryResult result) {
        if (result.getOutput() != null && !result.getOutput().isEmpty()) {
            this.msg.appendLine(result.getOutput());
        }
        this.msg.appendLine("> " + result.getMessage());
        this.msg.appendLine("> cost: " + result.getCostMs() + " ms");
    }
}
