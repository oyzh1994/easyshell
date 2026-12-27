package cn.oyzh.easyshell.tabs.terminal;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.tabs.ShellBaseTabController;
import cn.oyzh.easyshell.tabs.ShellSnippetAdapter;
import cn.oyzh.easyshell.terminal.ShellProcessTermWidget;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.text.FXText;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.tty.TtyProcessTtyConnector;
import javafx.event.Event;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.input.MouseEvent;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

/**
 * shell终端tab内容组件
 *
 * @author oyzh
 * @since 2025-03-20
 */
public class ShellTerminalTabController extends ShellBaseTabController implements ShellSnippetAdapter{

    /**
     * 根节点
     */
    @FXML
    private ShellProcessTermWidget widget;

    /**
     * 终端大小
     */
    @FXML
    private FXText termSize;

    /**
     * 初始化组件
     *
     * @throws IOException io异常
     */
    private void initWidget() throws IOException {
        TtyProcessTtyConnector connector =  this.widget.createTtyConnector();
        // 监听窗口大小
        connector.terminalSizeProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue != null) {
                this.termSize.text(newValue.getRows() + "x" + newValue.getColumns());
            }
        });
        this.widget.openSession(connector);
    }

    @Override
    public void initialize(URL url, ResourceBundle resource) {
        super.initialize(url, resource);
        try {
            this.initWidget();
        } catch (IOException ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

//    @Override
//    public void onTabClosed(Event event) {
//        super.onTabClosed(event);
//        this.widget.close();
//    }

    /**
     * 片段列表
     *
     * @param event 事件
     */
    @FXML
    private void snippet(MouseEvent event) {
        ShellSnippetAdapter.super.snippetList((Node) event.getSource());
    }

    @Override
    public void runSnippet(String content) throws IOException {
        this.widget.getTtyConnector().write(content);
    }

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        super.hideLeft();
    }

//    @Override
//    public void destroy() {
//        this.widget.destroy();
//        super.destroy();
//    }
}
