// 已停用：视图设计页统一到 cn.oyzh.easyshell.tabs.db.view.ShellDBViewDesignTab
// 与 cn.oyzh.easyshell.tabs.db.view.ShellDBViewDesignTabController。
// 本文件在原路径全文注释保留，仅作历史参考；方言差异由 ShellViewTarget 的实现提供。
// package cn.oyzh.easyshell.tabs.h2.view;
// 
// import cn.oyzh.easyshell.event.db.view.ShellDBViewEventUtil;
// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.easyshell.query.h2.ShellH2QueryEditor;
// import cn.oyzh.easyshell.query.h2.ShellH2QueryUtil;
// import cn.oyzh.easyshell.h2.generator.view.H2ViewCreateSqlGenerator;
// import cn.oyzh.easyshell.h2.object.H2View;
// import cn.oyzh.easyshell.h2.ShellH2Client;
// import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
// import cn.oyzh.fx.db.param.DBViewCreateParam;
// import cn.oyzh.fx.editor.incubator.Editor;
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
//  * H2 视图设计器控制器。
//  *
//  * @since 2026-11-03
//  */
// public class ShellH2ViewDesignTabController extends RichTabController {
// 
//     @FXML
//     private ShellH2QueryEditor definition;
// 
//     @FXML
//     private Editor preview;
// 
//     @FXML
//     private RichTabPane tabPane;
// 
//     @FXML
//     private FixedTab previewTab;
// 
//     private ShellH2Client client;
// 
//     private ShellH2SchemaTreeItem dbItem;
// 
//     private String originalName;
// 
//     private String pendingName;
// 
//     private String schema;
// 
//     private boolean unsaved;
// 
//     /**
//      * 初始化
//      *
//      * @param view   视图对象
//      * @param dbItem 模式节点
//      */
//     public void init(H2View view, ShellH2SchemaTreeItem dbItem) {
//         this.dbItem = dbItem;
//         this.client = dbItem.client();
//         // 补全需要连接的上下文，否则候选里只有关键字、搜不到表
//         ShellH2QueryUtil.bindCompletion(this.definition, this.client);
//         this.schema = view == null
//                 ? this.client.schema()
//                 : StringUtil.blankToDefault(view.getSchema(),
//                         StringUtil.blankToDefault(view.getDbName(), this.client.schema()));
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
//     private H2View buildView(String name) {
//         H2View view = new H2View();
//         view.setName(name);
//         view.setDbName(this.schema);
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
//         this.preview.text(H2ViewCreateSqlGenerator.createViewPreview(name, this.definition.getText()));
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
//             String targetName = this.originalName;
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
//             H2View view = this.buildView(targetName);
//             String previousName = this.originalName;
//             if (StringUtil.isBlank(previousName)) {
//                 DBViewCreateParam<H2View> param = new DBViewCreateParam<>(view);
//                 param.setDbName(this.schema);
//                 this.dbItem.createView(param);
//             } else {
//                 this.dbItem.alterView(view, previousName);
//             }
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
//         H2View view = this.client.selectView(this.client.viewParam(null, this.schema, this.originalName));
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
//      * 获取视图所属模式。
//      *
//      * @return 模式名称
//      */
//     public String schema() {
//         return this.schema;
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
//      * 获取模式节点
//      *
//      * @return 模式节点
//      */
//     public ShellH2SchemaTreeItem getDbItem() {
//         return this.dbItem;
//     }
// }
