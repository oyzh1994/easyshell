package cn.oyzh.easyshell.tabs.ssh.container;

import cn.oyzh.easyshell.ssh.ShellSSHClient;
import cn.oyzh.easyshell.tabs.ssh.ShellSSHDockerTabController;
import cn.oyzh.easyshell.tabs.ssh.podman.ShellSSHPodmanTabController;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.gui.tabs.ParentTabController;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import javafx.fxml.FXML;

import java.util.List;

/**
 * ssh-容器 tab内容组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellSSHContainerTabController extends ParentTabController {

    /**
     * 容器面板
     */
    @FXML
    private FXTab container;

    /**
     * docker
     */
    @FXML
    private ShellSSHDockerTabController dockerTabController;

    /**
     * podman
     */
    @FXML
    private ShellSSHPodmanTabController podmanTabController;

    /**
     * shell客户端
     */
    private ShellSSHClient client;

    /**
     * 获取ssh客户端
     *
     * @return ssh客户端
     */
    public ShellSSHClient getClient() {
        return client;
    }

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellSSHClient client) {
        this.client = client;
        if (this.dockerTabController != null) {
            this.dockerTabController.setClient(client);
        }
        if (this.podmanTabController != null) {
            this.podmanTabController.setClient(client);
        }
    }

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        this.container.selectedProperty().addListener((observableValue, aBoolean, t1) -> {
            if (t1) {
                this.initSelectedEngine();
            }
        });
    }

    /**
     * 初始化当前选中的容器引擎页签
     */
    private void initSelectedEngine() {
        if (this.dockerTabController != null) {
            this.dockerTabController.initIfSelected();
        }
        if (this.podmanTabController != null) {
            this.podmanTabController.initIfSelected();
        }
    }

    @Override
    public List<? extends RichTabController> getSubControllers() {
        return List.of(this.dockerTabController, this.podmanTabController);
    }
}
