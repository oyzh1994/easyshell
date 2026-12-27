package cn.oyzh.easyshell.tabs.ssh.docker;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.event.docker.ShellContainerRunEvent;
import cn.oyzh.easyshell.fx.docker.ShellDockerContainerStatusComboBox;
import cn.oyzh.easyshell.fx.docker.ShellDockerContainerTableView;
import cn.oyzh.easyshell.ssh.ShellSSHClient;
import cn.oyzh.easyshell.ssh.docker.ShellDockerExec;
import cn.oyzh.easyshell.tabs.ssh.ShellSSHDockerTabController;
import cn.oyzh.event.EventSubscribe;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.keyboard.KeyboardUtil;
import cn.oyzh.fx.plus.window.StageManager;
import javafx.fxml.FXML;
import javafx.scene.input.KeyEvent;

/**
 * docker容器tab内容组件
 *
 * @author oyzh
 * @since 2025-03-23
 */
public class ShellSSHDockerContainerTabController extends SubTabController {

    /**
     * 根节点
     */
    @FXML
    private FXTab root;

    /**
     * 刷新容器
     */
    @FXML
    private SVGGlyph refreshContainer;

    /**
     * 删除容器
     */
    @FXML
    private SVGGlyph deleteContainer;

    /**
     * 过滤容器
     */
    @FXML
    private ClearableTextField filterContainer;

    /**
     * 容器table
     */
    @FXML
    private ShellDockerContainerTableView containerTable;

    /**
     * 容器状态
     */
    @FXML
    private ShellDockerContainerStatusComboBox containerStatus;

    /**
     * 是否已初始化
     */
    private boolean initialized = false;

    /**
     * 初始化容器
     *
     * @param exec docker执行对象
     */
    public void init(ShellDockerExec exec) {
        if (this.initialized) {
            return;
        }
        this.initialized = true;
        try {
            this.containerTable.setExec(exec);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    public void onTabInit(FXTab tab) {
        try {
            super.onTabInit(tab);
            this.root.selectedProperty().addListener((observableValue, aBoolean, t1) -> {
                if (t1) {
                    this.init(this.client().dockerExec());
                }
            });
            this.filterContainer.addTextChangeListener((observableValue, aBoolean, t1) -> {
                this.containerTable.setFilterText(t1);
            });
            this.containerStatus.selectedIndexChanged((observableValue, aBoolean, t1) -> {
                if (this.containerTable == null) {
                    return;
                }
                this.containerTable.setStatus(t1.byteValue());
            });
            // 快捷键
            this.root.getContent().addEventFilter(KeyEvent.KEY_PRESSED, event -> {
                if (KeyboardUtil.search_keyCombination.match(event)) {
                    this.filterContainer.requestFocus();
                } else if (KeyboardUtil.refresh_keyCombination.match(event)) {
                    this.refreshContainer();
                } else if (KeyboardUtil.delete_keyCombination.match(event)) {
                    this.deleteContainer();
                }
            });
            // 绑定提示快捷键
            this.deleteContainer.setTipKeyCombination(KeyboardUtil.delete_keyCombination);
            this.filterContainer.setTipKeyCombination(KeyboardUtil.search_keyCombination);
            this.refreshContainer.setTipKeyCombination(KeyboardUtil.refresh_keyCombination);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    public ShellSSHDockerTabController parent() {
        return (ShellSSHDockerTabController) super.parent();
    }

    /**
     * 获取ssh客户端
     *
     * @return ssh客户端
     */
    public ShellSSHClient client() {
        return this.parent().getClient();
    }

    /**
     * 刷新容器
     */
    @FXML
    public void refreshContainer() {
        //        // 设置执行对象
        //        if (this.containerTable.getExec() == null) {
        //            this.containerTable.setExec(this.client().dockerExec());
        //        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                this.containerTable.loadContainer();
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    /**
     * 删除容器
     */
    @FXML
    private void deleteContainer() {
        this.containerTable.deleteContainer(this.containerTable.getSelectedItem(), false);
    }

    /**
     * 强制删除容器
     */
    @FXML
    private void deleteContainerForce() {
        this.containerTable.deleteContainer(this.containerTable.getSelectedItem(), true);
    }

    /**
     * 容器运行事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onContainerRun(ShellContainerRunEvent event) {
        if (event.data() == this.client().dockerExec()) {
            this.refreshContainer();
        }
    }

    //    @Override
    //    public void destroy() {
    //        this.containerTable.destroy();
    //        super.destroy();
    //    }
}
