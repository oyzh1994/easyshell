package cn.oyzh.easyshell.tabs.ssh;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.ssh.ShellSSHClient;
import cn.oyzh.easyshell.store.ShellConnectStore;
import cn.oyzh.easyshell.tabs.ShellParentTabController;
import cn.oyzh.easyshell.tabs.ssh.container.ShellSSHContainerTabController;
import cn.oyzh.easyshell.util.ShellClientUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.event.Event;
import javafx.fxml.FXML;
import javafx.scene.control.TabPane;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * ssh-tab内容组件
 *
 * @author oyzh
 * @since 2025-03-04
 */
public class ShellSSHTabController extends ShellParentTabController {

    /**
     * shell客户端
     */
    private ShellSSHClient client;

    /**
     * 连接储存
     */
    private final ShellConnectStore connectStore = ShellConnectStore.INSTANCE;

    /**
     * 获取ssh客户端
     *
     * @return ssh客户端
     */
    public ShellSSHClient getClient() {
        return client;
    }

    /**
     * 获取shell连接
     *
     * @return shell连接
     */
    public ShellConnect shellConnect() {
        return this.client.getShellConnect();
    }

    /**
     * 效率
     */
    @FXML
    private ShellSSHEffTabController effTabController;

    //    /**
    //     * 终端
    //     */
    //    @FXML
    //    private ShellSSHTermTabController termTabController;

    //    /**
    //     * 文件
    //     */
    //    @FXML
    //    private ShellSSHSFTPTabController sftpTabController;

    /**
     * 服务器信息页签
     */
    @FXML
    private FXTab serverTab;

    /**
     * 服务器信息控制器
     */
    private ShellSSHServerTabController serverTabController;

    /**
     * 容器页签
     */
    @FXML
    private FXTab containerTab;

    /**
     * 容器控制器
     */
    private ShellSSHContainerTabController containerTabController;

    /**
     * 进程页签
     */
    @FXML
    private FXTab processTab;

    /**
     * 进程控制器
     */
    private ShellSSHProcessTabController processTabController;

    /**
     * 监控页签
     */
    @FXML
    private FXTab monitorTab;

    /**
     * 监控控制器
     */
    private ShellSSHMonitorTabController monitorTabController;

    /**
     * 配置页签
     */
    @FXML
    private FXTab configTab;

    /**
     * 配置控制器
     */
    private ShellSSHConfigTabController configTabController;

    //    /**
    //     * 设置
    //     */
    //    private final ShellSetting setting = ShellSettingStore.SETTING;

    /**
     * 设置shell客户端
     *
     * @param connect 连接
     */
    public void init(ShellConnect connect) {
        this.client = ShellClientUtil.newClient(connect);
        // 监听连接状态
        this.client.addStateListener((observableValue, shellConnState, t1) -> {
            if (t1 == ShellConnState.INTERRUPTED) {
                MessageBox.warn(ShellI18nHelper.connectSuspended(this.client.connectName()), this.getWindow());
            }
        });
        StageManager.showMask(this.getWindow(),
                () -> {
                    try {
                        if (!this.client.isConnected()) {
                            this.client.start();
                        }
                        if (ThreadUtil.isInterrupted()) {
                            return;
                        }
                        if (!this.client.isConnected()) {
                            this.client.close();
                            MessageBox.warn(I18nHelper.connectFail(), this.getWindow());
                            this.closeTab();
                            return;
                        }
                        // 收起左侧
                        // if (this.setting.isHiddenLeftAfterConnected()) {
                        //     ShellEventUtil.layout1();
                        // }
                        this.hideLeft();
                        //                // 效率模式
                        //                if (this.setting.isEfficiencyMode()) {
                        this.effTabController.init();
                        //                } else {// 正常模式
                        //                    this.termTabController.init();
                        //                }
                        for (RichTabController controller : this.getSubControllers()) {
                            this.initClient(controller, this.client);
                        }
                    } catch (Throwable ex) {
                        if (!ThreadUtil.isInterrupted()) {
                            ex.printStackTrace();
                            MessageBox.exception(ex, this.getWindow());
                        }
                        this.closeTab();
                    }
                },
                this::closeTab
        );
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.bindLazyTab(this.serverTab, "/tabs/ssh/server/shellSSHServerTab.fxml");
        this.bindLazyTab(this.containerTab, "/tabs/ssh/container/shellSSHContainerTab.fxml");
        this.bindLazyTab(this.monitorTab, "/tabs/ssh/shellSSHMonitorTab.fxml");
        this.bindLazyTab(this.processTab, "/tabs/ssh/shellSSHProcessTab.fxml");
        this.bindLazyTab(this.configTab, "/tabs/ssh/config/shellSSHConfigTab.fxml");
    }

    /**
     * 绑定懒加载页签
     *
     * @param tab     占位页签
     * @param fxmlUrl FXML地址
     */
    private void bindLazyTab(FXTab tab, String fxmlUrl) {
        if (tab == null) {
            return;
        }
        tab.selectedProperty().addListener((observableValue, oldValue, newValue) -> {
            if (newValue) {
                FXUtil.runLater(() -> {
                    if (tab.isSelected()) {
                        this.loadLazyTab(tab, fxmlUrl);
                    }
                });
            }
        });
        if (tab.isSelected()) {
            FXUtil.runLater(() -> this.loadLazyTab(tab, fxmlUrl));
        }
    }

    /**
     * 加载懒加载页签
     *
     * @param placeholder 占位页签
     * @param fxmlUrl     FXML地址
     */
    private void loadLazyTab(FXTab placeholder, String fxmlUrl) {
        if (placeholder.hasProp("lazy:loading") || placeholder.hasProp("lazy:loaded")) {
            return;
        }
        placeholder.setProp("lazy:loading", true);
        try {
            FXMLResult result = FXMLLoaderExt.loadFromUrl(fxmlUrl);
            FXTab tab = result.node();
            RichTabController controller = result.controller();
            if (tab == null || controller == null) {
                placeholder.setProp("lazy:loading", false);
                JulLog.warn("load lazy tab failed, url:{}", fxmlUrl);
                return;
            }
            if (controller instanceof SubTabController subTabController) {
                subTabController.parent(this);
            }
            this.bindController(controller);
            controller.onTabInit(tab);
            this.initClient(controller, this.client);
            TabPane tabPane = placeholder.getTabPane();
            int index = tabPane == null ? -1 : tabPane.getTabs().indexOf(placeholder);
            if (index < 0) {
                controller.destroy();
                placeholder.setProp("lazy:loading", false);
                return;
            }
            placeholder.setProp("lazy:loaded", true);
            tabPane.getTabs().add(index, tab);
            tabPane.getSelectionModel().select(tab);
            tabPane.getTabs().remove(placeholder);
        } catch (Throwable ex) {
            placeholder.setProp("lazy:loading", false);
            JulLog.error("load lazy tab failed: " + fxmlUrl, ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 绑定懒加载页签控制器
     *
     * @param controller 页签控制器
     */
    private void bindController(RichTabController controller) {
        if (controller instanceof ShellSSHServerTabController tabController) {
            this.serverTabController = tabController;
        } else if (controller instanceof ShellSSHContainerTabController tabController) {
            this.containerTabController = tabController;
        } else if (controller instanceof ShellSSHProcessTabController tabController) {
            this.processTabController = tabController;
        } else if (controller instanceof ShellSSHMonitorTabController tabController) {
            this.monitorTabController = tabController;
        } else if (controller instanceof ShellSSHConfigTabController tabController) {
            this.configTabController = tabController;
        }
    }

    /**
     * 设置页签控制器客户端
     *
     * @param controller 页签控制器
     * @param client     客户端
     */
    private void initClient(RichTabController controller, ShellSSHClient client) {
        if (client == null) {
            return;
        }
        if (controller instanceof ShellSSHServerTabController tabController) {
            tabController.setClient(client);
        } else if (controller instanceof ShellSSHContainerTabController tabController) {
            tabController.setClient(client);
        } else if (controller instanceof ShellSSHProcessTabController tabController) {
            tabController.setClient(client);
        } else if (controller instanceof ShellSSHMonitorTabController tabController) {
            tabController.setClient(client);
        } else if (controller instanceof ShellSSHConfigTabController tabController) {
            tabController.setClient(client);
        }
    }

    @Override
    public void onTabClosed(Event event) {
        super.onTabClosed(event);
        IOUtil.closeAsync(this.client);
        // 保存设置
        this.connectStore.update(this.shellConnect());
        // // 展开左侧
        // if (this.setting.isHiddenLeftAfterConnected()) {
        //     ShellEventUtil.layout2();
        // }
    }

    @Override
    public List<? extends RichTabController> getSubControllers() {
        List<RichTabController> controllers = new ArrayList<>();
        if (this.containerTabController != null) {
            controllers.add(this.containerTabController);
        }
        if (this.serverTabController != null) {
            controllers.add(this.serverTabController);
        }
        if (this.processTabController != null) {
            controllers.add(this.processTabController);
        }
        if (this.monitorTabController != null) {
            controllers.add(this.monitorTabController);
        }
        if (this.configTabController != null) {
            controllers.add(this.configTabController);
        }
        //        if (this.setting.isEfficiencyMode()) {
        controllers.add(this.effTabController);
        //        } else {
        //            controllers.add(this.termTabController);
        //            controllers.add(this.sftpTabController);
        //        }
        return controllers;
    }

    /**
     * 运行片段
     *
     * @param content 内容
     * @throws IOException 异常
     */
    public void runSnippet(String content) throws IOException {
        //        if (this.effTabController != null) {
        this.effTabController.runSnippet(content);
        //        } else if (this.termTabController != null) {
        //            this.termTabController.runSnippet(content);
        //        }
    }

    //    @Override
    //    public void destroy() {
    ////        if (this.effTabController != null) {
    //            this.effTabController.destroy();
    ////        }
    ////        if (this.sftpTabController != null) {
    ////            this.sftpTabController.destroy();
    ////        }
    ////        if (this.termTabController != null) {
    ////            this.termTabController.destroy();
    ////        }
    //        this.dockerTabController.destroy();
    //        this.serverTabController.destroy();
    //        this.processTabController.destroy();
    //        this.monitorTabController.destroy();
    //        this.configTabController.destroy();
    //        super.destroy();
    //    }
}
