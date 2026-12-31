package cn.oyzh.easyshell.tabs.ssh;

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
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.event.Event;
import javafx.fxml.FXML;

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
     * 服务器信息
     */
    @FXML
    private ShellSSHServerTabController serverTabController;

    /**
     * 容器
     */
    @FXML
    private ShellSSHContainerTabController containerTabController;

    /**
     * 进程
     */
    @FXML
    private ShellSSHProcessTabController processTabController;

    /**
     * 监控
     */
    @FXML
    private ShellSSHMonitorTabController monitorTabController;

    /**
     * 配置
     */
    @FXML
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
                        this.serverTabController.setClient(this.client);
                        this.configTabController.setClient(this.client);
                        this.containerTabController.setClient(this.client);
                        this.monitorTabController.setClient(this.client);
                        this.processTabController.setClient(this.client);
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
        controllers.add(this.containerTabController);
        controllers.add(this.serverTabController);
        controllers.add(this.processTabController);
        controllers.add(this.monitorTabController);
        controllers.add(this.configTabController);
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
