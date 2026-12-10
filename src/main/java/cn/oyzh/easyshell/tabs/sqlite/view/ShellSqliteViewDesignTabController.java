// 已停用：视图设计页统一到 cn.oyzh.easyshell.tabs.db.view.ShellDBViewDesignTab
// 与 cn.oyzh.easyshell.tabs.db.view.ShellDBViewDesignTabController。
// 本文件在原路径全文注释保留，仅作历史参考；方言差异由 ShellViewTarget 的实现提供。
// package cn.oyzh.easyshell.tabs.sqlite.view;
// 
// import cn.oyzh.easyshell.event.db.view.ShellDBViewEventUtil;
// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.easyshell.fx.db.ShellDBEditor;
// import cn.oyzh.easyshell.query.sqlite.ShellSqliteQueryEditor;
// import cn.oyzh.easyshell.sqlite.generator.view.SQLiteViewCreateSqlGenerator;
// import cn.oyzh.easyshell.sqlite.object.SQLiteView;
// import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
// import cn.oyzh.easyshell.trees.sqlite.root.ShellSqliteRootTreeItem;
// import cn.oyzh.fx.gui.tabs.RichTabController;
// import cn.oyzh.fx.gui.tabs.RichTabPane;
// import cn.oyzh.fx.plus.information.MessageBox;
// import cn.oyzh.fx.plus.node.NodeGroupUtil;
// import cn.oyzh.fx.plus.controls.tab.FixedTab;
// import cn.oyzh.fx.plus.node.NodeUtil;
// import cn.oyzh.easyshell.util.ShellI18nHelper;
// import cn.oyzh.i18n.I18nHelper;
// import javafx.fxml.FXML;
// 
// /**
//  * SQLite 视图设计器控制器。
//  *
//  * @since 2026-11-03
//  */
// public class ShellSqliteViewDesignTabController extends RichTabController {
// 
//     @FXML
//     private ShellSqliteQueryEditor definition;
// 
//     @FXML
//     private ShellDBEditor preview;
// 
//     @FXML
//     private RichTabPane tabPane;
// 
//     @FXML
//     private FixedTab previewTab;
// 
//     private ShellSqliteClient client;
// 
//     private ShellSqliteRootTreeItem dbItem;
// 
//     private String originalName;
// 
//     private String pendingName;
// 
//     private boolean unsaved;
// 
//     /**
//      * 初始化
//      *
//      * @param view   视图对象
//      * @param dbItem 数据库树节点
//      */
//     public void init(SQLiteView view, ShellSqliteRootTreeItem dbItem) {
//         this.dbItem = dbItem;
//         // 补全需要连接的库/模式上下文，否则候选里只有关键字、搜不到表
//         this.definition.bindCompletion(dbItem);
//         this.client = dbItem.client();
//         this.originalName = view == null ? null : view.getName();
//         this.pendingName = this.originalName;
//         this.definition.text(view == null ? "" : StringUtil.blankToDefault(view.getDefinition(), ""));
//         this.unsaved = view == null;
//         if (view == null) {
//             NodeGroupUtil.disappear(this.getTab(), "action3");
//         } else {
//             NodeGroupUtil.display(this.getTab(), "action3");
//         }
//         this.definition.textProperty().addListener((observable, oldValue, newValue) -> this.unsaved = true);
//         this.definition.forgetHistory();
//     }
// 
//     /**
//      * 构建视图
//      *
//      * @param name 名称
//      * @return 处理结果
//      */
//     private SQLiteView buildView(String name) {
//         SQLiteView view = new SQLiteView();
//         view.setName(name);
//         view.setDefinition(this.definition.getText().trim());
//         return view;
//     }
// 
//     /**
//      * 初始化Preview
//      */
//     private void initPreview() {
//         String name = StringUtil.blankToDefault(
//                 StringUtil.blankToDefault(this.originalName, this.pendingName),
//                 I18nHelper.unnamedView());
//         this.preview.text(SQLiteViewCreateSqlGenerator.createViewPreview(name, this.definition.getText()));
//     }
// 
//     /**
//      * 保存
//      */
//     @FXML
//     private void save() {
//         try {
//             if (StringUtil.isBlank(this.definition.getText())) {
//                 MessageBox.warn(I18nHelper.pleaseInputContent(), this.getWindow());
//                 return;
//             }
//             String targetName = StringUtil.blankToDefault(
//                     this.originalName, this.pendingName);
//             if (StringUtil.isBlank(targetName)) {
//                 targetName = MessageBox.prompt(I18nHelper.pleaseInputViewName(),
//                         this.pendingName, this.getWindow());
//                 if (targetName == null) {
//                     return;
//                 }
//                 targetName = targetName.trim();
//                 if (StringUtil.isBlank(targetName)) {
//                     MessageBox.warn(I18nHelper.pleaseInputViewName(), this.getWindow());
//                     return;
//                 }
//                 this.pendingName = targetName;
//             }
//             SQLiteView view = this.buildView(targetName);
//             String previousName = this.originalName;
//             this.client.saveView(null, null, previousName, view);
//             this.originalName = targetName;
//             this.pendingName = targetName;
//             this.unsaved = false;
//             NodeGroupUtil.display(this.getTab(), "action3");
//             ShellDBViewEventUtil.viewAlerted(targetName, this.dbItem);
//             this.initPreview();
//             this.flushTab();
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
// 
//     /**
//      * 刷新
//      */
//     @FXML
//     private void refresh() {
//         if (this.originalName == null) {
//             return;
//         }
//         if (!MessageBox.confirm(ShellI18nHelper.confirmRefreshData(), this.getWindow())) {
//             return;
//         }
//         try {
//             SQLiteView view = this.client.selectView(this.client.viewParam(null, null, this.originalName));
//             if (view == null) {
//                 MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
//                 return;
//             }
//             this.definition.text(StringUtil.blankToDefault(view.getDefinition(), ""));
//             this.definition.forgetHistory();
//             this.unsaved = false;
//             this.flushTab();
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
// 
//     @Override
//     protected void bindListeners() {
//         super.bindListeners();
//         NodeUtil.nodeOnCtrlS(this.getTab() == null ? null : this.getTab().getContent(), this::save);
//         NodeUtil.nodeOnCtrlS(this.definition, this::save);
//         NodeUtil.nodeOnCtrlS(this.preview, this::save);
//         this.tabPane.selectedItemChanged((observable, oldTab, newTab) -> {
//             if (newTab == this.previewTab) {
//                 this.initPreview();
//             }
//         });
//     }
// 
//     /**
//      * 获取视图名称
//      *
//      * @return 视图名称
//      */
//     public String viewName() {
//         return StringUtil.blankToDefault(this.originalName, this.pendingName);
//     }
// 
//     /**
//      * 是否未保存
//      *
//      * @return 是否未保存
//      */
//     public boolean isUnsaved() {
//         return this.unsaved;
//     }
// 
//     /**
//      * 获取数据库树节点
//      *
//      * @return 数据库树节点
//      */
//     public ShellSqliteRootTreeItem getDbItem() {
//         return this.dbItem;
//     }
// }
