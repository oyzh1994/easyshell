package cn.oyzh.easyshell.tabs.kvrocks.query;

import cn.oyzh.easyshell.fx.ShellDataEditor;
import cn.oyzh.easyshell.query.kvrocks.ShellKVRocksQueryParam;
import cn.oyzh.easyshell.query.kvrocks.ShellKVRocksQueryResult;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import javafx.fxml.FXML;

/**
 * redis查询消息tab内容组件
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKVRocksQueryMsgTabController extends RichTabController {

    /**
     * 消息内容文本域
     */
    @FXML
    private ShellDataEditor msg;

    /**
     * 初始化查询消息
     *
     * @param param  查询参数
     * @param result 查询结果
     */
    public void init(ShellKVRocksQueryParam param, ShellKVRocksQueryResult result) {
        this.msg.appendLine(param.getContent());
        this.msg.appendLine("> " + result.getMessage());
        this.msg.appendLine(ShellI18nHelper.queryCostLine(result.costSeconds()));
    }
}
