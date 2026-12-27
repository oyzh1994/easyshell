package cn.oyzh.easyshell.controller.tool;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.driver.ShellProtocolDriverGuard;
import cn.oyzh.easyshell.module.ShellProtocolModules;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.ParentStageController;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * shell工具箱业务
 *
 * @author oyzh
 * @since 2025-03-03
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "tool/shellTool.fxml"
)
/**
 * Tool 控制器。
 *
 * @author oyzh
 * @since 2025-03-15
 */
public class ShellToolController extends ParentStageController {

    /**
     * 工具标签页容器
     */
    @FXML
    private FXTabPane tabPane;

    /**
     * IPMI 批量操作标签页控制器（由 IPMI 模块加载器动态创建）
     */
    private StageController ipmiBatchTabController;

    /**
     * 缓存
     */
    @FXML
    private ShellToolCacheTabController cacheTabController;

    /**
     * telnet（协议驱动可用时动态加载）
     */
    private StageController telnetTabController;

    /**
     * 端口扫描
     */
    @FXML
    private ShellToolPortScanTabController portScanTabController;

    /**
     * 网络扫描
     */
    @FXML
    private ShellToolNetworkScanTabController networkScanTabController;

    /**
     * zookeeper（协议驱动可用时动态加载）
     */
    private StageController zookeeperTabController;

    /**
     * 依赖协议驱动的工具标签页是否已初始化
     */
    private boolean driverToolTabsInitialized;

//    /**
//     * x11
//     */
//    @FXML
//    private ShellToolX11TabController x11TabController;

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.tools();
    }

    @Override
    public List<? extends StageController> getSubControllers() {
        this.initDriverToolTabs();
        List<StageController> controllers = new ArrayList<>();
        if (this.telnetTabController != null) {
            controllers.add(this.telnetTabController);
        }
        controllers.add(this.portScanTabController);
        controllers.add(this.networkScanTabController);
        if (this.zookeeperTabController != null) {
            controllers.add(this.zookeeperTabController);
        }
        if (this.ipmiBatchTabController != null) {
            controllers.add(this.ipmiBatchTabController);
        }
        controllers.add(this.cacheTabController);
//                this.x11TabController
        return controllers;
    }

    /**
     * 初始化依赖协议驱动的工具标签页（telnet、zookeeper、IPMI 批量操作）：
     * 统一按驱动可用性决定是否装载，驱动不可用时隐藏对应标签页，避免装载引用缺失类库的
     * 页面导致整个工具窗口打不开。
     */
    private void initDriverToolTabs() {
        if (this.driverToolTabsInitialized) {
            return;
        }
        this.driverToolTabsInitialized = true;
        // 原顺序：网络扫描、端口扫描、telnet、zookeeper、IPMI 批量操作、缓存；动态页均插在缓存页之前
        int index = 2;
        index = this.initDriverToolTab(index, "telnet", "/fxml/tool/shellToolTelnetTab.fxml");
        index = this.initDriverToolTab(index, "zookeeper", "/fxml/tool/shellToolZookeeperTab.fxml");
        this.initDriverToolTab(index, ShellProtocolModules.IPMI, null);
    }

    /**
     * 按协议驱动可用性加载一个工具标签页并插入到指定位置。
     *
     * <p>驱动不可用时隐藏该标签页；fxml 为 null 表示页面由协议模块加载器创建（模块隔离协议如
     * IPMI），否则按共享 FXML 页面装载。</p>
     *
     * @param index    插入位置
     * @param protocol 协议标识
     * @param fxml     FXML 路径，模块加载器创建的页面传 null
     * @return 下一个插入位置（未加载到页面时保持不变）
     */
    private int initDriverToolTab(int index, String protocol, String fxml) {
        if (!ShellProtocolDriverGuard.isProtocolAvailable(protocol)) {
            JulLog.info("{} tool tab hidden: protocol driver unavailable", protocol);
            return index;
        }
        FXTab tab = null;
        StageController controller = null;
        try {
            if (fxml == null) {
                // 模块隔离协议：标签页类与协议类库由模块加载器加载
                tab = ShellProtocolModules.newToolTab(protocol);
                if (tab != null && tab.getProp("_controller") instanceof StageController holder) {
                    controller = holder;
                }
            } else {
                FXMLResult result = this.loadToolTab(fxml);
                if (result != null && result.getNode() instanceof FXTab loaded) {
                    tab = loaded;
                    if (result.getController() instanceof StageController holder) {
                        controller = holder;
                    }
                }
            }
        } catch (Throwable ex) {
            JulLog.warn("load " + protocol + " tool tab failed: " + ex.getMessage(), ex);
        }
        if (tab == null) {
            return index;
        }
        this.rememberDriverToolTab(protocol, controller);
        this.insertToolTab(tab, index);
        return index + 1;
    }

    /**
     * 记录协议工具标签页控制器，供生命周期分派使用
     *
     * @param protocol   协议标识
     * @param controller 控制器，可为空
     */
    private void rememberDriverToolTab(String protocol, StageController controller) {
        if ("telnet".equals(protocol)) {
            this.telnetTabController = controller;
        } else if ("zookeeper".equals(protocol)) {
            this.zookeeperTabController = controller;
        } else if (ShellProtocolModules.IPMI.equals(protocol)) {
            this.ipmiBatchTabController = controller;
        }
    }

    /**
     * 加载工具标签页 FXML
     *
     * @param url FXML 路径
     * @return 加载结果，失败返回 null
     */
    private FXMLResult loadToolTab(String url) {
        try {
            return FXMLLoaderExt.loadFromUrl(url);
        } catch (Throwable ex) {
            JulLog.warn("load tool tab failed: " + url, ex);
            return null;
        }
    }

    /**
     * 在指定位置插入工具标签页
     *
     * @param tab   标签页
     * @param index 目标索引
     */
    private void insertToolTab(FXTab tab, int index) {
        if (this.tabPane == null) {
            return;
        }
        int position = Math.max(0, Math.min(index, this.tabPane.getTabs().size()));
        this.tabPane.getTabs().add(position, tab);
    }
}
