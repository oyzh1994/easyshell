package cn.oyzh.easyshell.tabs.ssh.docker;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.ssh.ShellSSHClient;
import cn.oyzh.easyshell.ssh.container.AbstractShellContainerExec;
import cn.oyzh.easyshell.tabs.ssh.container.ShellSSHContainerEngineTabController;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.ShellViewFactory;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;

/**
 * docker扩展tab内容组件
 *
 * @author oyzh
 * @since 2025-03-12
 */
public class ShellSSHDockerExtraTabController extends SubTabController {

    /**
     * 根节点
     */
    @FXML
    private FXTab root;

    /**
     * 重启按钮
     */
    @FXML
    private FXButton restartButton;

    /**
     * 查看信息按钮
     */
    @FXML
    private FXButton infoButton;

    /**
     * 查看版本按钮
     */
    @FXML
    private FXButton versionButton;

    /**
     * 修剪容器按钮
     */
    @FXML
    private FXButton pruneContainerButton;

    /**
     * 修剪镜像按钮
     */
    @FXML
    private FXButton pruneImageButton;

    /**
     * 修剪数据卷按钮
     */
    @FXML
    private FXButton pruneVolumeButton;

    /**
     * 修剪网络按钮
     */
    @FXML
    private FXButton pruneNetworkButton;

    /**
     * 查看Compose版本按钮
     */
    @FXML
    private FXButton composeVersionButton;

    @Override
    public ShellSSHContainerEngineTabController parent() {
        return (ShellSSHContainerEngineTabController) super.parent();
    }

    /**
     * 获取ssh客户端
     *
     * @return ssh客户端
     */
    public ShellSSHClient client() {
        return this.parent().getClient();
    }

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        this.updateButtonText();
        this.root.selectedProperty().addListener((observableValue, aBoolean, t1) -> {
            if (t1 && this.client() != null) {
                boolean supported = this.parent().getExec().supportsEngineRestart();
                this.restartButton.visible(supported);
                this.restartButton.managed(supported);
            }
        });
    }

    /**
     * 更新按钮文案
     */
    private void updateButtonText() {
        String engine = this.parent().getEngineName();
        this.infoButton.text(ShellI18nHelper.containerViewInfo(engine));
        this.versionButton.text(ShellI18nHelper.containerViewVersion(engine));
        this.pruneContainerButton.text(ShellI18nHelper.containerPruneContainer());
        this.pruneImageButton.text(ShellI18nHelper.containerPruneImage());
        this.pruneVolumeButton.text(ShellI18nHelper.containerPruneVolume());
        this.pruneNetworkButton.text(ShellI18nHelper.containerPruneNetwork());
        this.composeVersionButton.text(ShellI18nHelper.containerComposeVersion(engine));
        this.restartButton.text(ShellI18nHelper.containerRestartService(engine));
    }

    /**
     * docker信息
     */
    @FXML
    private void dockerInfo() {
        AbstractShellContainerExec exec = this.parent().getExec();
        StageManager.showMask(this.getWindow(), () -> {
            try {
                String output = exec.info();
                if (StringUtil.isBlank(output)) {
                    MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
                } else {
                    ShellViewFactory.dockerInfo(output);
                }
            } catch (Exception ex) {
                JulLog.error("container info failed", ex);
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    /**
     * docker版本
     */
    @FXML
    private void dockerVersion() {
        AbstractShellContainerExec exec = this.parent().getExec();
        StageManager.showMask(this.getWindow(), () -> {
            try {
                String output = exec.version();
                if (StringUtil.isBlank(output)) {
                    MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
                } else {
                    ShellViewFactory.dockerVersion(output);
                }
            } catch (Exception ex) {
                JulLog.error("container version failed", ex);
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    /**
     * docker compose版本
     */
    @FXML
    private void dockerComposeVersion() {
        AbstractShellContainerExec exec = this.parent().getExec();
        StageManager.showMask(this.getWindow(), () -> {
            try {
                String output = exec.composeVersion();
                MessageBox.info(output, this.getWindow());
            } catch (Exception ex) {
                JulLog.error("container compose version failed", ex);
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    /**
     * 重启docker
     */
    @FXML
    private void dockerRestart() {
        if (!this.parent().getExec().supportsEngineRestart()) {
            MessageBox.warn(I18nHelper.operationNotSupport(), this.getWindow());
            return;
        }
        if (this.client().isMacos() || this.client().isWindows()) {
            MessageBox.warn(I18nHelper.operationNotSupport(), this.getWindow());
            return;
        }
        if (!MessageBox.confirm(ShellI18nHelper.confirmRestart(), this.getWindow())) {
            return;
        }
        AbstractShellContainerExec exec = this.parent().getExec();
        StageManager.showMask(this.getWindow(), () -> {
            try {
                String output = exec.restartEngine();
                if (StringUtil.isNotBlank(output)) {
                    MessageBox.warn(output, this.getWindow());
                }
            } catch (Exception ex) {
                JulLog.error("restart container engine failed", ex);
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    /**
     * 清理容器
     */
    @FXML
    private void dockerPruneContainer() {
        AbstractShellContainerExec exec = this.parent().getExec();
        if (!MessageBox.confirm(I18nHelper.clearContainerData(), I18nHelper.areYouSure(), this.getWindow())) {
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                exec.pruneContainers();
                this.parent().loadContainer();
            } catch (Exception ex) {
                JulLog.error("prune containers failed", ex);
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    /**
     * 清理镜像
     */
    @FXML
    private void dockerPruneImage() {
        AbstractShellContainerExec exec = this.parent().getExec();
        if (!MessageBox.confirm(I18nHelper.clearImageData(), I18nHelper.areYouSure(), this.getWindow())) {
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                exec.pruneImages();
                this.parent().loadImage();
            } catch (Exception ex) {
                JulLog.error("prune images failed", ex);
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    /**
     * 清理网络
     */
    @FXML
    private void dockerPruneNetwork() {
        AbstractShellContainerExec exec = this.parent().getExec();
        if (!MessageBox.confirm(I18nHelper.clearNetworkData(), I18nHelper.areYouSure(), this.getWindow())) {
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                exec.pruneNetworks();
            } catch (Exception ex) {
                JulLog.error("prune networks failed", ex);
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    /**
     * 清理数据卷
     */
    @FXML
    private void dockerPruneVolume() {
        AbstractShellContainerExec exec = this.parent().getExec();
        if (!MessageBox.confirm(I18nHelper.clearVolumeData(), I18nHelper.areYouSure(), this.getWindow())) {
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                exec.pruneVolumes();
            } catch (Exception ex) {
                JulLog.error("prune volumes failed", ex);
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }
}