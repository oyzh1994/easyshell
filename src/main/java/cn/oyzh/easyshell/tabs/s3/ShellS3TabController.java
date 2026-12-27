package cn.oyzh.easyshell.tabs.s3;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.s3.ShellS3ClientV2;
import cn.oyzh.easyshell.tabs.ShellParentTabController;
import cn.oyzh.easyshell.util.ShellClientUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.event.Event;
import javafx.fxml.FXML;

import java.util.List;

/**
 * s3组件
 *
 * @author oyzh
 * @since 2025-03-05
 */
public class ShellS3TabController extends ShellParentTabController {

    /**
     * 文件
     */
    @FXML
    private ShellS3FileTabController fileTabController;

    /**
     * 桶
     */
    @FXML
    private ShellS3BucketTabController bucketTabController;

    // /**
    //  * 设置
    //  */
    // private final ShellSetting setting = ShellSettingStore.SETTING;

    /**
     * s3客户端
     */
    private ShellS3ClientV2 client;

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellS3ClientV2 client() {
        return this.client;
    }

    /**
     * 初始化
     *
     * @param shellConnect 连接
     */
    public void init(ShellConnect shellConnect) {
        this.client = ShellClientUtil.newClient(shellConnect);
        // 监听连接状态
        this.client.addStateListener((observableValue, shellConnState, t1) -> {
            if (t1 == ShellConnState.INTERRUPTED) {
                MessageBox.warn(ShellI18nHelper.connectSuspended(this.client.connectName()), this.getWindow());
            }
        });
        StageManager.showMask(this.getWindow(), () -> {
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
                this.fileTabController.init();
                // this.bucketTabController.init();
            } catch (Throwable ex) {
                if (!ThreadUtil.isInterrupted()) {
                    JulLog.error("Exception caught", ex);
                    MessageBox.exception(ex, this.getWindow());
                }
                this.closeTab();
            }
        }, this::closeTab);
    }

    @Override
    public void onTabClosed(Event event) {
        super.onTabClosed(event);
        IOUtil.closeAsync(this.client);
    }

    @Override
    public List<? extends RichTabController> getSubControllers() {
        return List.of(this.fileTabController, this.bucketTabController);
    }

    //    @Override
    //    public void destroy() {
    //        this.fileTabController.destroy();
    //        this.bucketTabController.destroy();
    //        super.destroy();
    //    }
}
