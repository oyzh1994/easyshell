package cn.oyzh.easyshell.tabs.ssh.podman;

import cn.oyzh.easyshell.ssh.container.AbstractShellContainerExec;
import cn.oyzh.easyshell.tabs.ssh.container.ShellSSHContainerEngineTabController;
import cn.oyzh.easyshell.tabs.ssh.docker.ShellSSHDockerContainerTabController;
import cn.oyzh.easyshell.tabs.ssh.docker.ShellSSHDockerDaemonTabController;
import cn.oyzh.easyshell.tabs.ssh.docker.ShellSSHDockerExtraTabController;
import cn.oyzh.easyshell.tabs.ssh.docker.ShellSSHDockerImageTabController;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import javafx.fxml.FXML;

import java.util.List;

/**
 * ssh-podman tab内容组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellSSHPodmanTabController extends ShellSSHContainerEngineTabController {

    /**
     * podman面板
     */
    @FXML
    private FXTab podman;

    /**
     * 容器
     */
    @FXML
    private ShellSSHDockerContainerTabController containerController;

    /**
     * 镜像
     */
    @FXML
    private ShellSSHDockerImageTabController imageController;

    /**
     * 配置文件
     */
    @FXML
    private ShellSSHDockerDaemonTabController daemonController;

    /**
     * 额外
     */
    @FXML
    private ShellSSHDockerExtraTabController extraController;

    @Override
    public AbstractShellContainerExec getExec() {
        return this.getClient().podmanExec();
    }

    @Override
    public String getEngineName() {
        return "Podman";
    }

    @Override
    public void init() {
        this.initialize(this.containerController);
    }

    @Override
    public void initIfSelected() {
        if (this.podman.selectedProperty().get()) {
            this.init();
        }
    }

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        this.podman.selectedProperty().addListener((observableValue, aBoolean, t1) -> {
            if (t1) {
                this.init();
            }
        });
    }

    @Override
    public void loadContainer() {
        this.containerController.refreshContainer();
    }

    @Override
    public void loadImage() {
        this.imageController.refreshImage();
    }

    @Override
    public List<? extends RichTabController> getSubControllers() {
        return List.of(this.containerController,
                this.imageController,
                this.daemonController,
                this.extraController);
    }
}
