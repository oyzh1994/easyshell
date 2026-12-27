package cn.oyzh.easyshell.controller.db.data;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.system.SystemUtil;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.connect.ShellConnectTextField;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.util.ShellClientUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DataTransportHandler;
import cn.oyzh.fx.db.data.ui.DBDataDumpTypeComboBox;
import cn.oyzh.fx.db.data.ui.DBDataTransportNameListView;
import cn.oyzh.fx.db.data.ui.DBDataTransportObjectListView;
import cn.oyzh.fx.plus.gui.text.area.MsgTextArea;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.node.NodeGroupUtil;
import cn.oyzh.fx.plus.util.Counter;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.scene.control.Tab;
import javafx.stage.WindowEvent;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import cn.oyzh.easyshell.db.data.ui.ShellDataDBTextField;

/**
 * 数据传输业务
 * <p>
 * 当前仅支持同种数据库之间传输，来源与目标必须为同一种数据库。
 *
 * @author oyzh
 * @since 2025-11-06
 */
@StageAttribute(
        multipliable = true,
        stageStyle = FXStageStyle.EXTENDED,
        value = FXConst.FXML_PATH + "db/data/shellDBDataTransport.fxml"
)
/**
 * DB Data Transport 控制器。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class ShellDBDataTransportController extends AbstractShellDBDataController {

    /**
     * 默认作用域名称
     */
    private String defaultScope;

    /**
     * 第一步
     */
    @FXML
    private FXVBox step1;

    /**
     * 第二步
     */
    @FXML
    private FXVBox step2;

    /**
     * 第三步
     */
    @FXML
    private FXVBox step3;

    /**
     * 第四步
     */
    @FXML
    private FXVBox step4;

    /**
     * 来源信息名称
     */
    @FXML
    private FXLabel sourceInfoName;

    /**
     * 来源库名称
     */
    @FXML
    private FXLabel sourceDatabaseName;

    /**
     * 目标信息名称
     */
    @FXML
    private FXLabel targetInfoName;

    /**
     * 目标库名称
     */
    @FXML
    private FXLabel targetDatabaseName;

    /**
     * 来源信息
     */
    @FXML
    private ShellConnectTextField sourceInfo;

    /**
     * 目标信息
     */
    @FXML
    private ShellConnectTextField targetInfo;

    /**
     * 来源库组件（可搜索、可选择）
     */
    @FXML
    private ShellDataDBTextField sourceDatabase;

    /**
     * 目标库组件（可搜索、可选择）
     */
    @FXML
    private ShellDataDBTextField targetDatabase;

    /**
     * 来源主机
     */
    @FXML
    private FXLabel sourceHost;

    /**
     * 目标主机
     */
    @FXML
    private FXLabel targetHost;

    /**
     * 来源服务版本
     */
    @FXML
    private FXLabel sourceVersion;

    /**
     * 目标服务版本
     */
    @FXML
    private FXLabel targetVersion;

    /**
     * 来源服务类型
     */
    @FXML
    private FXLabel sourceType;

    /**
     * 目标服务类型
     */
    @FXML
    private FXLabel targetType;

    /**
     * 来源客户端
     */
    private Object sourceClient;

    /**
     * 目标客户端
     */
    private Object targetClient;

    /**
     * 适配器
     */
    private ShellDataAdapter adapter;

    /**
     * 能力
     */
    private ShellDataCapabilities capabilities;

    /**
     * 结束传输按钮
     */
    @FXML
    private FXButton stopTransportBtn;

    /**
     * 传输状态
     */
    @FXML
    private FXLabel transportStatus;

    /**
     * 传输消息
     */
    @FXML
    private MsgTextArea transportMsg;

    /**
     * 对象选择容器
     */
    @FXML
    private FXTabPane tableRoot;

    /**
     * 类型组件
     */
    @FXML
    private FXTab typePane;

    /**
     * 表组件
     */
    @FXML
    private FXTab tablePane;

    /**
     * 视图组件
     */
    @FXML
    private FXTab viewPane;

    /**
     * 函数组件
     */
    @FXML
    private FXTab functionPane;

    /**
     * 过程组件
     */
    @FXML
    private FXTab procedurePane;

    /**
     * 触发器组件
     */
    @FXML
    private FXTab triggerPane;

    /**
     * 序列组件
     */
    @FXML
    private FXTab sequencePane;

    /**
     * 事件组件
     */
    @FXML
    private FXTab eventPane;

    /**
     * 表列表
     */
    @FXML
    private DBDataTransportNameListView tableList;

    /**
     * 类型列表
     */
    @FXML
    private DBDataTransportNameListView typeList;

    /**
     * 视图列表
     */
    @FXML
    private DBDataTransportNameListView viewList;

    /**
     * 函数列表
     */
    @FXML
    private DBDataTransportNameListView functionList;

    /**
     * 过程列表
     */
    @FXML
    private DBDataTransportNameListView procedureList;

    /**
     * 触发器列表
     */
    @FXML
    private DBDataTransportNameListView triggerList;

    /**
     * 序列列表
     */
    @FXML
    private DBDataTransportNameListView sequenceList;

    /**
     * 事件列表
     */
    @FXML
    private DBDataTransportNameListView eventList;

    /**
     * 遇到错误时继续
     */
    @FXML
    private FXCheckBox continueWithErrors;

    /**
     * 数据类型
     */
    @FXML
    private DBDataDumpTypeComboBox dataType;

    /**
     * 传输操作任务
     */
    private Thread execTask;

    /**
     * 计数器
     */
    private final Counter counter = new Counter();

    /**
     * 传输处理器
     */
    private DataTransportHandler transportHandler;

    /**
     * 执行传输
     */
    @FXML
    private void doTransport() {
        // 重置参数
        this.counter.reset();
        // 清理信息
        this.transportMsg.clear();
        this.transportStatus.clear();
        // 生成传输处理器
        if (this.transportHandler == null) {
            this.transportHandler = this.adapter.createTransportHandler();
            this.transportHandler.setMessageHandler(str -> this.transportMsg.appendLine(str));
            this.transportHandler.setProcessedHandler(count -> {
                this.counter.incr(count.intValue());
                this.updateStatus(I18nHelper.transportInProgress());
            });
        } else {
            this.transportHandler.interrupt(false);
        }
        this.transportHandler.setContinueWithErrors(this.continueWithErrors.isSelected());
        // 回填传输参数
        this.adapter.applyTransportHandler(this.transportHandler,
                this.sourceClient,
                this.targetClient,
                this.sourceDatabase.getSelectedItem(),
                this.targetDatabase.getSelectedItem(),
                this.dataType.getSelectedIndex(),
                this.collectObjects());
        // 开始处理
        NodeGroupUtil.disable(this.stage, "exec");
        this.stage.appendTitle(ShellI18nHelper.phaseTransportInProgress());
        // 执行传输
        this.execTask = ThreadUtil.start(() -> {
            try {
                this.stopTransportBtn.enable();
                // 更新状态
                this.updateStatus(I18nHelper.transportStarting());
                // 执行传输
                this.transportHandler.doAction();
                // 更新状态
                this.updateStatus(I18nHelper.transportFinished());
            } catch (Exception e) {
                if (e.getClass().isAssignableFrom(InterruptedException.class)) {
                    this.updateStatus(I18nHelper.operationCancel());
                    MessageBox.okToast(I18nHelper.operationCancel(), this.getWindow());
                } else {
                    JulLog.error("Exception caught", e);
                    this.updateStatus(I18nHelper.operationFail());
                    MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
                }
            } finally {
                // 结束处理
                NodeGroupUtil.enable(this.stage, "exec");
                this.stopTransportBtn.disable();
                this.stage.restoreTitle();
                SystemUtil.gcLater();
            }
        });
    }

    /**
     * 收集待传输对象
     *
     * @return 对象集合
     */
    private Map<ShellDataObjectType, List<DBDataTransportObject>> collectObjects() {
        Map<ShellDataObjectType, List<DBDataTransportObject>> objects = new EnumMap<>(ShellDataObjectType.class);
        objects.put(ShellDataObjectType.CUSTOM_TYPE, this.typeList.getSelectedObjects());
        objects.put(ShellDataObjectType.TABLE, this.tableList.getSelectedObjects());
        objects.put(ShellDataObjectType.VIEW, this.viewList.getSelectedObjects());
        objects.put(ShellDataObjectType.FUNCTION, this.functionList.getSelectedObjects());
        objects.put(ShellDataObjectType.PROCEDURE, this.procedureList.getSelectedObjects());
        objects.put(ShellDataObjectType.TRIGGER, this.triggerList.getSelectedObjects());
        objects.put(ShellDataObjectType.SEQUENCE, this.sequenceList.getSelectedObjects());
        objects.put(ShellDataObjectType.EVENT, this.eventList.getSelectedObjects());
        return objects;
    }

    /**
     * 结束传输
     */
    @FXML
    private void stopTransport() {
        ThreadUtil.interrupt(this.execTask);
        this.execTask = null;
        if (this.transportHandler != null) {
            this.transportHandler.interrupt();
        }
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.sourceInfo.selectedItemChanged(newValue -> {
            StageManager.showMask(this.getWindow(), () -> this.doConnect(1, newValue));
        });
        this.targetInfo.selectedItemChanged(newValue -> {
            StageManager.showMask(this.getWindow(), () -> this.doConnect(2, newValue));
        });
        this.sourceDatabase.selectedItemChanged(newValue -> {
            if (newValue != null) {
                this.sourceDatabaseName.setText(newValue);
            } else {
                this.sourceDatabaseName.clear();
            }
            this.clearList();
        });
        this.targetDatabase.selectedItemChanged(newValue -> {
            if (newValue != null) {
                this.targetDatabaseName.setText(newValue);
            } else {
                this.targetDatabaseName.clear();
            }
            this.clearList();
        });
        this.tableRoot.selectedItemChanged((observable, oldValue, newValue) -> this.flushPaneTexts());
        this.typeList.setSelectedChanged(() -> this.flushPaneText(this.typePane, this.typeList));
        this.viewList.setSelectedChanged(() -> this.flushPaneText(this.viewPane, this.viewList));
        this.tableList.setSelectedChanged(() -> this.flushPaneText(this.tablePane, this.tableList));
        this.functionList.setSelectedChanged(() -> this.flushPaneText(this.functionPane, this.functionList));
        this.procedureList.setSelectedChanged(() -> this.flushPaneText(this.procedurePane, this.procedureList));
        this.triggerList.setSelectedChanged(() -> this.flushPaneText(this.triggerPane, this.triggerList));
        this.sequenceList.setSelectedChanged(() -> this.flushPaneText(this.sequencePane, this.sequenceList));
        this.eventList.setSelectedChanged(() -> this.flushPaneText(this.eventPane, this.eventList));
    }

    /**
     * 执行连接
     *
     * @param type    类型 1: 源 2: 目标
     * @param connect 连接
     */
    private void doConnect(int type, ShellConnect connect) {
        try {
            if (type == 1) {
                if (connect != null) {
                    ShellBaseClient client = ShellClientUtil.newClient(connect);
                    this.adapter = this.adapterOf(client);
                    this.capabilities = this.adapter.capabilities();
                    this.initPanes();
                    if (this.sourceClient instanceof ShellBaseClient oldClient) {
                        oldClient.close();
                    }
                    this.sourceHost.text(connect.getHost());
                    this.sourceType.text(connect.getType());
                    this.sourceInfoName.text(connect.getName());
                    this.sourceClient = client;
                    client.start();
                    this.sourceVersion.text(this.adapter.version(client));
                    this.sourceDatabase.enable();
                    this.sourceDatabase.init(this.adapter, client, StringUtil.blankToDefault(this.defaultScope,
                            this.adapter.defaultScope(client)));
                    this.sourceDatabase.selectFirstIfBlank();
                } else {
                    this.sourceHost.clear();
                    this.sourceType.clear();
                    this.sourceVersion.clear();
                    this.sourceInfoName.clear();
                    this.sourceDatabase.disable();
                    this.sourceDatabase.clearItems();
                }
            } else {
                if (connect != null) {
                    ShellBaseClient client = ShellClientUtil.newClient(connect);
                    ShellDataAdapter targetAdapter = this.adapterOf(client);
                    if (this.sourceClient != null && targetAdapter != this.adapterOf(this.sourceClient)) {
                        MessageBox.warn(I18nHelper.pleaseCheckDatabase(), this.getWindow());
                        return;
                    }
                    if (this.targetClient instanceof ShellBaseClient oldClient) {
                        oldClient.close();
                    }
                    this.targetHost.text(connect.getHost());
                    this.targetType.text(connect.getType());
                    this.targetInfoName.text(connect.getName());
                    this.targetClient = client;
                    client.start();
                    this.targetVersion.text(targetAdapter.version(client));
                    this.targetDatabase.enable();
                    this.targetDatabase.init(targetAdapter, client, targetAdapter.defaultScope(client));
                    this.targetDatabase.selectFirstIfBlank();
                } else {
                    this.targetHost.clear();
                    this.targetType.clear();
                    this.targetVersion.clear();
                    this.targetInfoName.clear();
                    this.targetDatabase.disable();
                    this.targetDatabase.clearItems();
                }
            }
            this.clearList();
        } catch (Throwable ex) {
            MessageBox.warn(I18nHelper.connectInitFail(), this.getWindow());
            JulLog.error("Exception caught", ex);
        }
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.stage.hideOnEscape();
        ShellConnect connect = this.getProp("connect");
        this.defaultScope = this.getProp("dbName");
        if (connect != null) {
            // 提前解析适配器，用于裁剪页签
            ShellBaseClient client = ShellClientUtil.newClient(connect);
            this.adapter = this.adapterOf(client);
            this.capabilities = this.adapter.capabilities();
            this.initPanes();
            this.initConnectFilters();
            this.sourceInfo.selectItem(connect);
        }
    }

    /**
     * 初始化连接过滤器，仅允许选择同种数据库的连接
     */
    private void initConnectFilters() {
        String prototype = ShellDataAdapters.prototypeOf(this.adapter.getDialect());
        if (prototype != null) {
            this.sourceInfo.setFilterMode(prototype);
            this.targetInfo.setFilterMode(prototype);
        }
    }

    @Override
    public void onWindowHidden(WindowEvent event) {
        super.onWindowHidden(event);
        this.stopTransport();
        try {
            if (this.sourceClient instanceof ShellBaseClient sourceClient) {
                sourceClient.close();
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        try {
            if (this.targetClient instanceof ShellBaseClient targetClient) {
                targetClient.close();
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
    }

    /**
     * 按能力裁剪对象页签
     */
    private void initPanes() {
        if (this.capabilities == null) {
            return;
        }
        this.removePane(this.tablePane, ShellDataObjectType.TABLE);
        this.removePane(this.typePane, ShellDataObjectType.CUSTOM_TYPE);
        this.removePane(this.viewPane, ShellDataObjectType.VIEW);
        this.removePane(this.functionPane, ShellDataObjectType.FUNCTION);
        this.removePane(this.procedurePane, ShellDataObjectType.PROCEDURE);
        this.removePane(this.triggerPane, ShellDataObjectType.TRIGGER);
        this.removePane(this.sequencePane, ShellDataObjectType.SEQUENCE);
        this.removePane(this.eventPane, ShellDataObjectType.EVENT);
    }

    /**
     * 移除不支持的页签
     *
     * @param pane 页签
     * @param type 对象类型
     */
    private void removePane(FXTab pane, ShellDataObjectType type) {
        if (!this.capabilities.supportTransportObject(type)) {
            this.tableRoot.getTabs().remove(pane);
        }
    }

    /**
     * 更新状态
     *
     * @param extraMsg 额外信息
     */
    private void updateStatus(String extraMsg) {
        if (extraMsg != null) {
            this.counter.setExtraMsg(extraMsg);
        }
        this.transportStatus.text(this.counter.unknownFormat());
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.transportTitle();
    }

    /**
     * 显示第一步
     */
    @FXML
    private void showStep1() {
        this.step2.disappear();
        this.step1.display();
    }

    /**
     * 显示第二步
     */
    @FXML
    private void showStep2() {
        ShellConnect sourceInfo = this.sourceInfo.getSelectedItem();
        ShellConnect targetInfo = this.targetInfo.getSelectedItem();
        String sourceDatabase = this.sourceDatabase.getSelectedItem();
        String targetDatabase = this.targetDatabase.getSelectedItem();
        if (sourceInfo == null) {
            this.sourceInfo.requestFocus();
            MessageBox.warn(I18nHelper.pleaseSelectSourceConnect(), this.getWindow());
            return;
        }
        if (targetInfo == null) {
            this.targetInfo.requestFocus();
            MessageBox.warn(I18nHelper.pleaseSelectTargetConnect(), this.getWindow());
            return;
        }
        if (sourceDatabase == null) {
            this.sourceDatabase.requestFocus();
            MessageBox.warn(I18nHelper.pleaseSelectSourceDatabase(), this.getWindow());
            return;
        }
        if (targetDatabase == null) {
            this.targetDatabase.requestFocus();
            MessageBox.warn(I18nHelper.pleaseSelectTargetDatabase(), this.getWindow());
            return;
        }
        if (this.sameDatabase(sourceInfo, targetInfo) && StringUtil.equalsIgnoreCase(sourceDatabase, targetDatabase)) {
            this.targetDatabase.requestFocus();
            MessageBox.warn(I18nHelper.pleaseCheckDatabase(), this.getWindow());
            return;
        }
        this.step1.disappear();
        this.step3.disappear();
        this.step4.disappear();
        this.step2.display();
    }

    /**
     * 是否同一个数据库
     *
     * @param sourceConnect 来源连接
     * @param targetConnect 目标连接
     * @return 结果
     */
    private boolean sameDatabase(ShellConnect sourceConnect, ShellConnect targetConnect) {
        if (StringUtil.equalsIgnoreCase(sourceConnect.getName(), targetConnect.getName())) {
            return true;
        }
        // 文件数据库：同一文件路径视为同一个数据库
        String sourceHost = sourceConnect.getHost();
        String targetHost = targetConnect.getHost();
        return StringUtil.isNotBlank(sourceHost) && StringUtil.equalsIgnoreCase(sourceHost, targetHost);
    }

    /**
     * 显示第三步
     */
    @FXML
    private void showStep3() {
        try {
            String scope = this.sourceDatabase.getSelectedItem();
            this.loadObjects(this.typeList, scope, ShellDataObjectType.CUSTOM_TYPE);
            this.loadObjects(this.tableList, scope, ShellDataObjectType.TABLE);
            this.loadObjects(this.viewList, scope, ShellDataObjectType.VIEW);
            this.loadObjects(this.functionList, scope, ShellDataObjectType.FUNCTION);
            this.loadObjects(this.procedureList, scope, ShellDataObjectType.PROCEDURE);
            this.loadObjects(this.triggerList, scope, ShellDataObjectType.TRIGGER);
            this.loadObjects(this.sequenceList, scope, ShellDataObjectType.SEQUENCE);
            this.loadObjects(this.eventList, scope, ShellDataObjectType.EVENT);
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
            return;
        }
        this.step2.disappear();
        this.step4.disappear();
        this.flushPaneTexts();
        this.step3.display();
    }

    /**
     * 加载对象列表
     *
     * @param listView 列表
     * @param scope    作用域名称
     * @param type     对象类型
     */
    private void loadObjects(DBDataTransportNameListView listView, String scope, ShellDataObjectType type) {
        if (!this.capabilities.supportTransportObject(type)) {
            return;
        }
        if (listView.isItemEmpty()) {
            listView.of(this.adapter.objects(this.sourceClient, scope, type));
        }
    }

    /**
     * 显示第四步
     */
    @FXML
    private void showStep4() {
        this.step3.disappear();
        this.step4.display();
    }

    /**
     * 清理数据列表
     */
    private void clearList() {
        this.typeList.clearItems();
        this.tableList.clearItems();
        this.viewList.clearItems();
        this.functionList.clearItems();
        this.procedureList.clearItems();
        this.triggerList.clearItems();
        this.sequenceList.clearItems();
        this.eventList.clearItems();
    }

    /**
     * 刷新全部页签文字
     */
    private void flushPaneTexts() {
        this.flushPaneText(this.typePane, this.typeList);
        this.flushPaneText(this.tablePane, this.tableList);
        this.flushPaneText(this.viewPane, this.viewList);
        this.flushPaneText(this.functionPane, this.functionList);
        this.flushPaneText(this.procedurePane, this.procedureList);
        this.flushPaneText(this.triggerPane, this.triggerList);
        this.flushPaneText(this.sequencePane, this.sequenceList);
        this.flushPaneText(this.eventPane, this.eventList);
    }

    /**
     * 刷新页签文字
     *
     * @param pane     页签
     * @param listView 列表
     */
    private void flushPaneText(FXTab pane, DBDataTransportNameListView listView) {
        if (pane.getTabPane() == null) {
            return;
        }
        pane.setAppendText("(" + listView.getSelectedSize() + "/" + listView.getItemSize() + ")");
    }

    /**
     * 全选当前对象列表
     */
    @FXML
    private void selectAll() {
        this.selectObjects(true);
    }

    /**
     * 取消全选当前对象列表
     */
    @FXML
    private void unselectAll() {
        this.selectObjects(false);
    }

    /**
     * 设置当前对象列表的选中状态
     *
     * @param selected 选中状态
     */
    private void selectObjects(boolean selected) {
        Tab tab = this.tableRoot.getSelectedItem();
        if (tab == null || !(tab.getContent() instanceof DBDataTransportObjectListView listView)) {
            return;
        }
        for (FXCheckBox item : listView.getItems()) {
            item.setSelected(selected);
        }
        this.flushPaneTexts();
    }
}
