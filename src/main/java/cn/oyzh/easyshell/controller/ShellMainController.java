package cn.oyzh.easyshell.controller;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.controller.llm.ShellChatController;
import cn.oyzh.easyshell.controller.main.ConnectController;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellSetting;
import cn.oyzh.easyshell.driver.ShellProtocolDriverGuard;
import cn.oyzh.easyshell.event.llm.ShellChatEvent;
import cn.oyzh.easyshell.event.tree.ShellTreeItemChangedEvent;
import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.easyshell.tabs.ShellTabPane;
import cn.oyzh.easyshell.trees.connect.ShellConnectTreeItem;
import cn.oyzh.event.EventSubscribe;
import cn.oyzh.fx.plus.controller.ParentStageController;
import cn.oyzh.fx.plus.controller.SubStageController;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.pane.FXSplitPane;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.gui.event.Layout1Event;
import cn.oyzh.fx.plus.gui.event.Layout2Event;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;
import javafx.fxml.FXML;

import java.util.List;

/**
 * shell主页
 *
 * @author oyzh
 * @since 2023-08-16
 */
public class ShellMainController extends ParentStageController {

    /**
     * 默认聊天分栏值
     */
    private static final double DEFAULT_CHAT_DIVIDER_POSITION = 0.65;

    /**
     * 跟节点
     */
    @FXML
    private FXSplitPane root;

    /**
     * 连接组件
     */
    @FXML
    private FXVBox connect;

    /**
     * 聊天组件
     */
    @FXML
    private FXVBox chat;

    /**
     * shell切换面板
     */
    @FXML
    private ShellTabPane tabPane;

    /**
     * 连接
     */
    @FXML
    private ConnectController connectController;

    /**
     * 聊天
     */
    @FXML
    private ShellChatController chatController;

    /**
     * 设置对象
     */
    private final ShellSetting setting = ShellSettingStore.SETTING;

    /**
     * 获取TabPane
     *
     * @return 获取到的TabPane
     */
    public ShellTabPane getTabPane() {
        return tabPane;
    }

    /**
     * 刷新窗口标题
     *
     * @param connect ssh连接
     */
    private void flushViewTitle(ShellConnect connect) {
        if (connect != null) {
            this.stage.appendTitle(" (" + connect.getName() + ")");
        } else {
            this.stage.restoreTitle();
        }
    }

    /**
     * 树节点变化事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void treeItemChanged(ShellTreeItemChangedEvent event) {
        if (event.data() instanceof ShellConnectTreeItem item) {
            this.flushViewTitle(item.value());
        } else {
            this.flushViewTitle(null);
        }
    }

    /**
     * 布局2
     *
     * @param event 事件
     */
    @EventSubscribe
    private void layout2(Layout2Event event) {
        // 全屏模式忽略
        if (this.setting.isLayout2()) {
            return;
        }
        this.connect.display();
        if (!this.root.isShowDivider0()) {
            this.root.setShowDivider0(true);
            double positions_0 = this.root.getPosition0(0.25);
            double positions_1 = this.chatDividerPosition();
            this.root.setDividerPositions(positions_0, positions_1);
        }
    }

    /**
     * 布局1
     *
     * @param event 事件
     */
    @EventSubscribe
    private void layout1(Layout1Event event) {
        // 全屏模式忽略
        if (this.setting.isLayout2()) {
            return;
        }
        this.connect.disappear();
        if (this.root.isShowDivider0()) {
            this.root.recordPosition0();
            this.root.setShowDivider0(false);
            double positions_1 = this.chatDividerPosition();
            this.root.setDividerPositions(0, positions_1);
        }
    }

    /**
     * 获取聊天分栏位置。
     *
     * @return 聊天分栏位置
     */
    private double chatDividerPosition() {
        if (this.chat.isVisible() && this.root.getWidth() > 0 && this.chat.getWidth() > 0) {
            return 1 - this.chat.getWidth() / this.root.getWidth();
        }
        return this.chat.isVisible() ? this.root.getPosition1(DEFAULT_CHAT_DIVIDER_POSITION) : 1;
    }

    /**
     * 显示聊天
     */
    private void showChat() {
        // 前置拦截：LLM 驱动未安装时绝不展开，也不加载聊天 FXML。
        // 放在 showChat 而不是调用方，保证任何入口想展开都必须先过闸。
        if (!ShellProtocolDriverGuard.verifyBeforeChat()) {
            return;
        }
        if (this.chatController == null) {
            StageManager.showMask(this.getWindow(), () -> {
                try {
                    this.ensureChat();
                    this.displayChat();
                } catch (Exception ex) {
                    MessageBox.exception(ex, getWindow());
                }
            });
            return;
        }
        this.displayChat();
    }

    /**
     * 显示已加载的聊天页面
     */
    private void displayChat() {
        if (this.chatController == null) {
            return;
        }
        double positions_0 = this.connect.isVisible() ? this.root.getPosition0(0.25) : 0;
        double positions_1 = this.root.getPosition1(DEFAULT_CHAT_DIVIDER_POSITION);
        this.chat.display();
        this.root.setShowDivider1(true);
        this.root.setDividerPositions(positions_0, positions_1);
        this.root.requestLayout();
        FXUtil.runWait(() -> this.root.layout());
    }

    /**
     * 首次显示聊天时再加载聊天面板，避免启动时加载大模型相关组件。
     */
    private void ensureChat() {
        if (this.chatController != null) {
            return;
        }
        if (this.stage == null) {
            JulLog.warn("load chat view before stage initialize");
            return;
        }
        FXMLResult result = FXMLLoaderExt.loadFromUrl("/fxml/llm/shellChat.fxml");
        if (!(result.node() instanceof FXVBox chatNode)
                || !(result.controller() instanceof ShellChatController controller)) {
            JulLog.warn("load chat view failed");
            return;
        }
        int index = this.root.indexOf(this.chat);
        if (index < 0) {
            JulLog.warn("chat placeholder not found");
            return;
        }
        this.root.setItem(index, chatNode);
        this.chat = chatNode;
        this.chatController = controller;
        controller.setParent(this);
        controller.onStageInitialize(this.stage);
        controller.onWindowShown(null);
        controller.onWindowShowing(null);
    }

    /**
     * 隐藏聊天
     */
    private void hideChat() {
        if (this.chat.isVisible()) {
            this.root.recordPosition1();
        }
        this.chat.disappear();
        this.root.setShowDivider1(false);
        double positions_0 = this.connect.isVisible() ? this.root.getPosition0(0.25) : 0;
        this.root.setDividerPositions(positions_0, 1);
        this.root.requestLayout();
        this.root.layout();
    }

    /**
     * 聊天
     *
     * @param event 事件
     */
    @EventSubscribe
    public void chat(ShellChatEvent event) {
        if (this.chat.isVisible()) {
            this.hideChat();
        } else {
            // 展开动作统一走 showChat，校验放在那边兜底；未装 LLM 驱动时
            // 不会加载聊天 FXML，避免 NoClassDefFoundError。
            this.showChat();
        }
    }

    @Override
    public void onStageInitialize(StageAdapter stage) {
        super.onStageInitialize(stage);
        this.hideChat();
        // 全屏模式
        if (this.setting.isLayout2()) {
            this.connect.setVisible(false);
            this.connect.setManaged(false);
            this.root.setShowDivider0(false);
            this.root.setDividerPositions(0, 1);
        } else {
            this.connect.setVisible(true);
            this.connect.setManaged(true);
            this.root.setDividerPositions(0.25, 1);
        }
    }

    @Override
    public List<SubStageController> getSubControllers() {
        // 全屏模式
        if (this.setting.isLayout2()) {
            return this.chatController == null ? List.of() : List.of(this.chatController);
        }
        if (this.chatController == null) {
            return List.of(this.connectController);
        }
        return List.of(this.connectController, this.chatController);
    }
}
