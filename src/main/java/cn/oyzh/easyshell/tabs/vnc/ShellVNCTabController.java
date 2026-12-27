package cn.oyzh.easyshell.tabs.vnc;

import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.tabs.ShellBaseTabController;
import cn.oyzh.easyshell.util.ShellClientUtil;
import cn.oyzh.easyshell.vnc.ShellVNCClient;
import cn.oyzh.easyshell.vnc.ShellVNCRenderService;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.event.Event;
import javafx.fxml.FXML;
import javafx.scene.control.ScrollPane;
import org.jfxvnc.net.rfb.render.ConnectInfoEvent;
import org.jfxvnc.ui.control.VncImageView;
import org.jfxvnc.ui.service.VncRenderService;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * vnc组件（基于org.jfxvnc:jfxvnc 2.x）
 *
 * @author oyzh
 * @since 2025-05-23
 */
public class ShellVNCTabController extends ShellBaseTabController {

    /**
     * 根节点
     */
    @FXML
    private ScrollPane root;

    /**
     * vnc视图
     */
    @FXML
    private VncImageView vncView;

    /**
     * vnc渲染组件
     */
    private VncRenderService renderService;

    /**
     * vnc客户端
     */
    private ShellVNCClient client;

    /**
     * 执行 client 操作。
     *
     * @return 处理结果。
     */
    public ShellVNCClient client() {
        return this.client;
    }

    /**
     * 执行 shellConnect 操作。
     *
     * @return 处理结果。
     */
    public ShellConnect shellConnect() {
        return this.client.getShellConnect();
    }

    /**
     * 初始化
     */
    public void init(ShellConnect shellConnect) {
        this.client = ShellClientUtil.newClient(shellConnect);
        // 监听连接状态
        this.client.addStateListener((observableValue, shellConnState, t1) -> {
            if (t1 == ShellConnState.INTERRUPTED) {
                MessageBox.warn("[" + this.client.connectName() + "] " + I18nHelper.connectSuspended(), this.getWindow());
            }
        });
        // 初始化组件
        this.initRenderService();
        // 设置渲染组件
        this.client.setRenderProtocol(this.renderService);
        // 执行连接
        StageManager.showMask(this.getWindow(), () -> {
            try {
                if (!this.client.isConnected()) {
                    this.client.start();
                }
                if (!this.client.isConnected()) {
                    MessageBox.warn(I18nHelper.connectFail(), this.getWindow());
                    this.closeTab();
                    return;
                }
                // 收起左侧
                this.hideLeft();
                // 初始化缩放
                this.initScale();
            } catch (Throwable ex) {
                MessageBox.exception(ex, this.getWindow());
                this.closeTab();
            }
        });
    }

    /**
     * 初始化渲染组件
     */
    private void initRenderService() {
        this.renderService = new ShellVNCRenderService();
        this.renderService.setEventConsumer(this.vncView);
        this.renderService.serverCutTextProperty().addListener((l, old, text) -> this.vncView.addClipboardText(text));
        this.renderService.getConfiguration().clientCursorProperty().addListener((l, a, b) -> this.vncView.setUseClientCursor(b));
        this.renderService.inputEventListenerProperty().addListener(l -> this.vncView.registerInputEventListener(this.renderService.inputEventListenerProperty().get()));
        // 2.x 视图与渲染服务的缩放通过属性双向同步（旧版 setZoomLevel/onZoom 已移除）
        this.renderService.zoomLevelProperty().addListener((observable, oldValue, newValue) -> this.vncView.zoomLevelProperty().set(newValue.doubleValue()));
        this.vncView.zoomLevelProperty().addListener((observable, oldValue, newValue) -> this.renderService.zoomLevelProperty().set(newValue.doubleValue()));
        // 连接信息就绪后缩放（2.x 用 connectInfoProperty 取代 frameWidth/frameHeight）
        this.renderService.connectInfoProperty().addListener((observable, oldValue, newValue) -> this.initScale());
        // 按键监听
        this.getTab().selectedProperty().addListener((observable, oldValue, newValue) -> {
            this.vncView.setDisable(!newValue);
        });
    }

    @Override
    public void onTabClosed(Event event) {
        super.onTabClosed(event);
        IOUtil.close(this.client);
    }

    @Override
    public void onTabCloseRequest(Event event) {
        super.onTabCloseRequest(event);
        this.vncView.unregisterInputEventListener();
    }

    /**
     * 初始化缩放
     */
    private void initScale() {
        ConnectInfoEvent info = this.renderService.connectInfoProperty().get();
        if (info == null || info.frameWidth() <= 0 || info.frameHeight() <= 0) {
            return;
        }
        double width = this.root.getWidth() - 4;
        double scale1 = width / info.frameWidth();
        double height = this.root.getHeight() - 4;
        double scale2 = height / info.frameHeight();
        this.renderService.zoomLevelProperty().set(Math.min(scale1, scale2));
    }

    @Override
    public void initialize(URL location, ResourceBundle resourceBundle) {
        super.initialize(location, resourceBundle);
        this.root.widthProperty().addListener((observable, oldValue, newValue) -> this.initScale());
        this.root.heightProperty().addListener((observable, oldValue, newValue) -> this.initScale());
    }
}
