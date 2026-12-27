package cn.oyzh.easyshell.tabs.db.view;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.view.ShellViewTarget;
import cn.oyzh.easyshell.event.db.view.ShellDBViewEventUtil;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.gui.tabs.RichTabPane;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.tab.FixedTab;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.node.NodeGroupUtil;
import cn.oyzh.fx.plus.node.NodeUtil;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.beans.value.ObservableValue;
import javafx.fxml.FXML;
import javafx.scene.Node;
import cn.oyzh.easyshell.fx.db.ShellDBEditor;

/**
 * 视图设计标签内容组件
 * <p>
 * 各数据库共用此组件。定义、注释、预览统一实现；方言特有高级特性由
 * {@link ShellViewTarget#viewAdvancedFxml()} 指向的面板（实现 {@link ShellDBViewAdvanced}）
 * 动态加载，无高级特性方言隐藏高级特性 Tab。
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class ShellDBViewDesignTabController extends RichTabController {

    /**
     * 视图对象
     */
    private DBView view;

    /**
     * 视图设计目标
     */
    private ShellViewTarget<?> target;

    /**
     * 定义编辑器容器
     */
    @FXML
    private FXTab definitionTab;

    /**
     * 定义编辑器（由方言目标创建）
     */
    private ShellQueryEditor definition;

    /**
     * 注释
     */
    @FXML
    private FXTextArea comment;

    /**
     * 注释页签
     */
    @FXML
    private FixedTab commentTab;

    /**
     * 高级特性容器
     */
    @FXML
    private FXVBox advancedBox;

    /**
     * 高级特性面板
     */
    private ShellDBViewAdvanced advanced;

    /**
     * 高级特性 Tab
     */
    @FXML
    private FixedTab advancedTab;

    /**
     * 预览
     */
    @FXML
    private ShellDBEditor preview;

    /**
     * 切换面板
     */
    @FXML
    private RichTabPane tabPane;

    /**
     * 预览 Tab
     */
    @FXML
    private FixedTab previewTab;

    /**
     * 数据监听器
     */
    private DBStatusListener listener;

    /**
     * 未保存标志位
     */
    private boolean unsaved;

    /**
     * 新数据标志位
     */
    private boolean newData;

    /**
     * 初始化中标志位
     */
    private boolean initiating;

    /**
     * 初始化
     *
     * @param view   视图对象
     * @param target 视图设计目标
     */
    public void init(DBView view, ShellViewTarget<?> target) {
        this.target = target;
        this.view = view;
        this.newData = view == null || view.isNew();
        StageManager.showMask(this.getWindow(), this::doInit);
    }

    /**
     * 重命名后原地重载：按新名称更新共享对象并重新加载信息。
     * <p>
     * 不走遮罩、不重复绑定监听，仅重新执行信息加载。树节点与本页共享同一对象，
     * 因此先按新名更新对象，定义查询才能命中重命名后的对象。
     *
     * @param newName 重命名后的新名称
     */
    public void reloadRenamed(String newName) {
        if (this.view == null) {
            return;
        }
        this.view.setName(newName);
        this.newData = false;
        this.initInfo();
    }

    /**
     * 执行初始化
     */
    private void doInit() {
        this.initDefinitionEditor();
        this.initCommentTab();
        this.initAdvancedPane();
        this.initDBListener();
        this.initInfo();
    }

    /**
     * 按方言能力控制注释页签：不支持的方言没有可持久化的视图注释，直接移除页签，
     * 避免用户编辑后保存无效（MySQL/MariaDB/H2/SQLite）。
     */
    private void initCommentTab() {
        if (!this.target.supportViewComment()) {
            this.tabPane.removeTab(this.commentTab);
        }
    }

    /**
     * 初始化定义编辑器
     */
    private void initDefinitionEditor() {
        if (this.definition != null) {
            DBStatusListenerManager.unbindListener(this.definition, this.listener);
            this.definitionTab.content(this.definition);
        }
        this.definition = this.target.newViewDefinitionEditor();
        if (this.definition == null) {
            return;
        }
        this.definition.initNode();
        this.definition.setFlexWidth("100%");
        this.definition.setFlexHeight("100%");
        this.definitionTab.content(this.definition);
        this.definition.setLineNumbersEnabled(false);
        this.target.bindViewCompletion(this.definition);
    }

    /**
     * 初始化方言高级特性面板
     */
    private void initAdvancedPane() {
        this.advancedBox.clearChild();
        this.advanced = null;
        String fxml = this.target.viewAdvancedFxml();
        boolean hasAdvanced = StringUtil.isNotBlank(fxml);
        if (!hasAdvanced) {
            // FixedTab 没有 visible/managed 属性，没有高级特性的方言直接移除页签
            this.tabPane.removeTab(this.advancedTab);
            return;
        }
        try {
            FXMLResult result = FXMLLoaderExt.loadFromUrl(fxml);
            if (result.getController() == null) {
                return;
            }
            this.advanced = (ShellDBViewAdvanced) result.getController();
            if (result.getNode() instanceof Node node) {
                this.advancedBox.addChild(node);
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 初始化数据监听器
     */
    private void initDBListener() {
        if (this.listener != null) {
            this.listener.destroy();
            DBStatusListenerManager.unbindListener(this.comment, this.listener);
            if (this.definition != null) {
                DBStatusListenerManager.unbindListener(this.definition, this.listener);
            }
            if (this.advanced != null) {
                this.advanced.unbindChanged(this.listener);
            }
        }
        String name = (this.view == null ? "" : this.view.getSchema() + ":") + (this.view == null ? "" : this.view.getName());
        this.listener = new DBStatusListener(name) {
            @Override
            public void changed(ObservableValue<?> observable, Object oldValue, Object newValue) {
                initChangedFlag();
            }
        };
        DBStatusListenerManager.bindListener(this.comment, this.listener);
        if (this.definition != null) {
            DBStatusListenerManager.bindListener(this.definition, this.listener);
        }
        if (this.advanced != null) {
            this.advanced.bindChanged(this.listener);
        }
    }

    /**
     * 初始化变更标志
     */
    private void initChangedFlag() {
        if (!this.initiating) {
            this.unsaved = true;
            this.flushTab();
        }
    }

    /**
     * 初始化信息
     */
    protected void initInfo() {
        this.initiating = true;
        if (this.preview != null) {
            this.preview.setDialect(this.target.getDialect());
        }
        if (this.newData) {
            this.unsaved = true;
            this.comment.clear();
            NodeGroupUtil.disappear(this.getTab(), "action3");
        } else {
            this.view = this.target.designSelectView(this.view.getName());
            this.comment.text(this.view == null ? null : this.view.getComment());
            if (this.definition != null) {
                this.definition.text(this.view == null ? null : this.view.getDefinition());
                this.definition.forgetHistory();
            }
            NodeGroupUtil.display(this.getTab(), "action3");
        }
        if (this.advanced != null) {
            this.advanced.init(this.target, this.view, this.newData);
        }
        FXUtil.runPulse(() -> this.initiating = false);
    }

    /**
     * 刷新
     */
    @FXML
    private void refresh() {
        if (!MessageBox.confirm(ShellI18nHelper.confirmRefreshData(), this.getWindow())) {
            return;
        }
        try {
            this.init(this.view, this.target);
            this.flushTab();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 保存
     */
    @FXML
    private void save() {
        StageManager.showMask(this.getWindow(), this::doSave);
    }

    /**
     * 执行保存
     */
    private void doSave() {
        try {
            DBView tempView = this.tempData();
            String viewName;
            if (this.newData) {
                viewName = MessageBox.prompt(I18nHelper.pleaseInputViewName(), this.viewName, this.getWindow());
                if (viewName == null) {
                    return;
                }
                this.viewName = viewName;
                tempView.setName(viewName);
            } else {
                viewName = this.view.getName();
            }
            if (this.newData) {
                this.target.designCreateView(tempView);
                DBView created = this.target.designSelectView(viewName);
                this.target.getViewTypeChild().addView(created);
                this.initDBListener();
            } else {
                this.target.designAlertView(tempView);
                ShellDBViewEventUtil.viewAlerted(viewName, this.target.treeItem());
            }
            this.unsaved = false;
            this.newData = false;
            this.view = tempView;
            this.initInfo();
            this.initPreview();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        } finally {
            this.flushTab();
        }
    }

    /**
     * 视图名称（新建时由用户输入）
     */
    private String viewName;

    /**
     * 获取临时数据
     *
     * @return 临时数据
     */
    private DBView tempData() {
        DBView temp = this.target.newView();
        if (this.view != null) {
            temp.setName(this.view.getName());
            // 新建视图可能只带名称，作用域仍以设计目标为准
            if (StringUtil.isNotBlank(this.view.getDbName())) {
                temp.setDbName(this.view.getDbName());
            }
            if (StringUtil.isNotBlank(this.view.getSchema())) {
                temp.setSchema(this.view.getSchema());
            }
        }
        temp.setComment(this.comment.getTextTrim());
        if (this.definition != null) {
            temp.setDefinition(this.definition.getTextTrim());
        }
        if (this.advanced != null) {
            this.advanced.apply(temp);
        }
        return temp;
    }

    /**
     * 初始化预览
     */
    private void initPreview() {
        if (this.preview == null) {
            return;
        }
        DBView temp = this.tempData();
        String sql;
        if (this.newData) {
            DBViewCreateParam<DBView> param = new DBViewCreateParam<>(temp);
            param.setView(temp);
            if (StringUtil.isBlank(param.getViewName())) {
                param.setViewName("Unnamed_View");
            }
            sql = this.target.createViewSql(param);
        } else {
            DBViewAlertParam<DBView> param = new DBViewAlertParam<>(temp);
            param.setView(temp);
            sql = this.target.alertViewSql(param);
        }
        this.preview.text(sql);
    }

    /**
     * 获取视图对象
     *
     * @return 视图对象
     */
    public DBView getView() {
        return this.view;
    }

    /**
     * 获取视图设计目标
     *
     * @return 设计目标
     */
    public ShellViewTarget<?> getTarget() {
        return this.target;
    }

    /**
     * 是否未保存
     *
     * @return 是否未保存
     */
    public boolean isUnsaved() {
        return this.unsaved;
    }

    /**
     * 设置未保存标志
     *
     * @param unsaved 未保存标志
     */
    public void setUnsaved(boolean unsaved) {
        this.unsaved = unsaved;
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        NodeUtil.nodeOnCtrlS(this.getTab() == null ? null : this.getTab().getContent(), this::save);
        if (this.definition != null) {
            NodeUtil.nodeOnCtrlS(this.definition, this::save);
        }
        NodeUtil.nodeOnCtrlS(this.preview, this::save);
        this.tabPane.selectedItemChanged((observable, oldTab, newTab) -> {
            if (newTab == this.previewTab) {
                this.initPreview();
            }
        });
    }
}
