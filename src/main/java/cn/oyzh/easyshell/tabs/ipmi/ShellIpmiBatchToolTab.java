package cn.oyzh.easyshell.tabs.ipmi;

import cn.oyzh.easyshell.module.ModuleLease;
import cn.oyzh.easyshell.module.ModuleManaged;
import cn.oyzh.fx.plus.controls.tab.FixedTab;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.scene.Node;

/**
 * 工具箱 IPMI 批量操作标签页：由 IPMI 模块加载器定义，经协议模块入口动态加入工具窗口。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class ShellIpmiBatchToolTab extends FixedTab implements ModuleManaged {

    /**
     * 模块租约：标签页所属工具窗口存活期间保持 IPMI 模块加载器存活
     */
    private ModuleLease moduleLease;

    /**
     * 内容控制器
     */
    private ShellIpmiBatchToolTabController controller;

    /**
     * 创建 IPMI 批量操作标签页
     *
     * @return 标签页
     */
    public static ShellIpmiBatchToolTab of() {
        ShellIpmiBatchToolTab tab = new ShellIpmiBatchToolTab();
        // 标签页标题与 Telnet/Zookeeper 等工具页保持一致的固定协议名，不走 i18n
        tab.setText("IPMI");
        FXMLLoaderExt loader = new FXMLLoaderExt();
        Node content = loader.load("/fxml/tool/shellToolIpmiBatchTab.fxml");
        tab.setContent(content);
        Object controller = loader.getController();
        if (controller instanceof ShellIpmiBatchToolTabController batchController) {
            tab.controller = batchController;
            batchController.setToolTab(tab);
            if (tab.moduleLease != null) {
                batchController.setModuleLease(tab.moduleLease);
            }
        }
        tab.setProp("_controller", tab.controller);
        return tab;
    }

    @Override
    public void onModuleLease(ModuleLease lease) {
        this.moduleLease = lease;
        if (this.controller != null) {
            this.controller.setModuleLease(lease);
        }
    }
}
