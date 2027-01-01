package cn.oyzh.easyshell.tabs.dragonfly.query;

import cn.oyzh.easyshell.fx.ShellDataEditor;
import cn.oyzh.easyshell.query.dragonfly.ShellDragonflyQueryParam;
import cn.oyzh.easyshell.query.dragonfly.ShellDragonflyQueryResult;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import javafx.fxml.FXML;

/**
 * dragonfly查询消息tab内容组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyQueryMsgTabController extends RichTabController {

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
    public void init(ShellDragonflyQueryParam param, ShellDragonflyQueryResult result) {
        this.msg.appendLine(param.getContent());
        this.msg.appendLine("> " + result.getMessage());
        this.msg.appendLine(ShellI18nHelper.queryCostLine(result.costSeconds()));
    }
}
