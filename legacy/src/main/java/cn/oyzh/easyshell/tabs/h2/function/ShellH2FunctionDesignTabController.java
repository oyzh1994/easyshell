// 已停用：H2 函数/过程设计页控制器已由 tabs/db/routine 下的公共控制器取代。
// 本文件整体保留为注释，仅作历史参考，不再参与编译。
//
// package cn.oyzh.easyshell.tabs.h2.function;
//
// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.easyshell.event.db.function.ShellDBFunctionEventUtil;
// import cn.oyzh.easyshell.event.db.procedure.ShellDBProcedureEventUtil;
// import cn.oyzh.easyshell.fx.ShellDataEditor;
// import cn.oyzh.easyshell.h2.generator.function.H2FunctionSqlGenerator;
// import cn.oyzh.easyshell.h2.object.H2Routine;
// import cn.oyzh.easyshell.query.h2.ShellH2QueryEditor;
// import cn.oyzh.easyshell.query.h2.ShellH2QueryUtil;
// import cn.oyzh.easyshell.trees.h2.function.H2RoutineKind;
// import cn.oyzh.easyshell.trees.h2.function.ShellH2RoutinesTreeItem;
// import cn.oyzh.easyshell.trees.h2.root.ShellH2RootTreeItem;
// import cn.oyzh.easyshell.util.ShellI18nHelper;
// import cn.oyzh.fx.editor.incubator.Editor;
// import cn.oyzh.fx.plus.tabs.gui.RichTabController;
// import cn.oyzh.fx.plus.field.text.gui.ClearableTextField;
// import cn.oyzh.fx.plus.controls.button.FXCheckBox;
// import cn.oyzh.fx.plus.information.MessageBox;
// import cn.oyzh.fx.plus.node.NodeUtil;
// import cn.oyzh.fx.plus.util.FXUtil;
// import cn.oyzh.fx.plus.window.StageManager;
// import cn.oyzh.i18n.I18nHelper;
// import javafx.fxml.FXML;
//
// /**
//  * H2 函数设计器控制器。
//  *
//  * @since 2026-11-29
//  */
// public class ShellH2FunctionDesignTabController extends RichTabController {
//
//     @FXML
//     private ShellH2QueryEditor source;
//
//     @FXML
//     private ClearableTextField method;
//
//     @FXML
//     private FXCheckBox deterministic;
//
//     @FXML
//     private Editor preview;
//
//     private H2Routine function;
//
//     private ShellH2RoutinesTreeItem group;
//
//     private String originalName;
//
//     private boolean newData;
//
//     private boolean unsaved;
//
//     private boolean initiating;
//
//     /**
//      * 初始化
//      *
//      * @param function 参数
//      * @param group 组
//      */
//     public void init(H2Routine function, ShellH2RoutinesTreeItem group) {
//         this.group = group;
//         // 补全需要连接的上下文，否则候选里只有关键字、搜不到表
//         ShellH2QueryUtil.bindCompletion(this.source, group.client());
//         this.function = function == null ? new H2Routine() : function;
//         this.function.setSchema(group.schema());
//         this.function.setType(group.kind().name());
//         this.newData = StringUtil.isBlank(this.function.getName());
//         this.originalName = this.newData ? null : this.function.getName();
//         this.initiating = true;
//         StageManager.showMask(this.getWindow(), this::initInfo);
//     }
//
//     /** 重命名后按新名称原地重载：H2 方言按 originalName 查询，需同步更新。 */
//     public void reloadRenamed(String newName) {
//         if (this.function == null) {
//             return;
//         }
//         this.function.setName(newName);
//         this.originalName = newName;
//         this.newData = false;
//         this.initInfo();
//     }
//
//     /**
//      * 初始化信息
//      */
//     private void initInfo() {
//         try {
//             if (!this.newData && this.originalName != null) {
//                 H2Routine current = this.group.client().selectRoutine(
//                         this.group.dbName(), this.group.schema(), this.originalName);
//                 if (current != null) {
//                     this.function = current;
//                 }
//             }
//             this.source.text(this.newData && StringUtil.isBlank(this.function.getDefinition())
//                     ? (this.isProcedure()
//                     ? """
//                       void execute(String value) {
//                           System.out.println(value);
//                       }
//                       """
//                     : """
//                       int evaluate(int value) {
//                           return value;
//                       }
//                       """)
//                     : StringUtil.blankToDefault(this.function.getDefinition(), ""));
//             this.source.forgetHistory();
//             this.method.setText(StringUtil.blankToDefault(this.function.getExternalName(), ""));
//             this.deterministic.setSelected(this.function.isDeterministic());
//             this.unsaved = this.newData;
//             this.initPreview();
//             this.flushTab();
//         } finally {
//             FXUtil.runPulse(() -> this.initiating = false);
//         }
//     }
//
//     @Override
//     protected void bindListeners() {
//         super.bindListeners();
//         this.source.textProperty().addListener((observable, oldValue, newValue) -> this.changed());
//         this.method.addTextChangeListener((observable, oldValue, newValue) -> this.changed());
//         this.deterministic.selectedChanged((observable, oldValue, newValue) -> this.changed());
//         NodeUtil.nodeOnCtrlS(this.getTab() == null ? null : this.getTab().getContent(), this::save);
//         NodeUtil.nodeOnCtrlS(this.source, this::save);
//         NodeUtil.nodeOnCtrlS(this.method, this::save);
//     }
//
//     /**
//      * 执行changed处理
//      */
//     private void changed() {
//         if (!this.initiating) {
//             this.unsaved = true;
//             this.initPreview();
//             this.flushTab();
//         }
//     }
//
//     /**
//      * 保存
//      */
//     @FXML
//     private void save() {
//         StageManager.showMask(this.getWindow(), this::doSave);
//     }
//
//     /**
//      * 执行保存
//      */
//     private void doSave() {
//         try {
//             String definition = this.source.getText().strip();
//             String externalName = this.method.getTextTrim();
//             if (StringUtil.isBlank(definition) && StringUtil.isBlank(externalName)) {
//                 MessageBox.warn("Java source or external method is required", this.getWindow());
//                 return;
//             }
//             if (StringUtil.isNotBlank(definition) && StringUtil.isNotBlank(externalName)) {
//                 MessageBox.warn("Java source and external method cannot both be set", this.getWindow());
//                 return;
//             }
//             String targetName = this.originalName;
//             if (this.newData) {
//                 targetName = MessageBox.prompt(this.isProcedure()
//                                 ? I18nHelper.pleaseInputProcedureName()
//                                 : I18nHelper.pleaseInputFunctionName(),
//                         targetName, this.getWindow());
//                 if (targetName == null) {
//                     return;
//                 }
//                 targetName = targetName.trim();
//                 if (StringUtil.isBlank(targetName)) {
//                     MessageBox.warn(this.isProcedure()
//                             ? I18nHelper.pleaseInputProcedureName()
//                             : I18nHelper.pleaseInputFunctionName(), this.getWindow());
//                     return;
//                 }
//                 if (this.group.client().selectRoutine(this.group.dbName(), this.group.schema(), targetName) != null) {
//                     MessageBox.warn(ShellI18nHelper.alreadyExists(targetName), this.getWindow());
//                     return;
//                 }
//             }
//             this.originalName = targetName;
//             H2Routine target = new H2Routine();
//             target.setSchema(this.group.schema());
//             target.setName(targetName);
//             target.setType(this.group.kind().name());
//             target.setDefinition(StringUtil.blankToDefault(definition, null));
//             target.setExternalName(StringUtil.blankToDefault(externalName, null));
//             target.setDeterministic(this.deterministic.isSelected());
//             boolean newData = this.newData;
//             H2Routine saved = newData
//                     ? this.group.client().createRoutine(target)
//                     : this.group.client().alterRoutine(this.originalName, target);
//             this.function = saved;
//             this.originalName = targetName;
//             // 发布新增/结构变更事件，供已打开页面刷新例程缓存
//             if (newData) {
//                 if (this.isProcedure()) {
//                     ShellDBProcedureEventUtil.procedureAdded(saved, this.group.parent());
//                 } else {
//                     ShellDBFunctionEventUtil.functionAdded(saved, this.group.parent());
//                 }
//             } else if (this.isProcedure()) {
//                 ShellDBProcedureEventUtil.procedureAlerted(saved, this.group.parent());
//             } else {
//                 ShellDBFunctionEventUtil.functionAlerted(saved, this.group.parent());
//             }
//             this.newData = false;
//             this.unsaved = false;
//             // 旧实现：直接刷新例程分组，已改为由新增/结构变更事件驱动（ShellH2TabPane 统一订阅），原文注释保留待清理
// //            this.group.reloadChild();
//             this.initInfo();
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         } finally {
//             this.flushTab();
//         }
//     }
//
//     /**
//      * 刷新
//      */
//     @FXML
//     private void refresh() {
//         if (!MessageBox.confirm(ShellI18nHelper.confirmRefreshData(), this.getWindow())) {
//             return;
//         }
//         if (this.newData) {
//             this.init(new H2Routine(), this.group);
//             return;
//         }
//         H2Routine current = this.group.client().selectRoutine(
//                 this.group.dbName(), this.group.schema(), this.originalName);
//         if (current == null) {
//             MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
//             return;
//         }
//         this.init(current, this.group);
//     }
//
//     /**
//      * 初始化Preview
//      */
//     private void initPreview() {
//         H2Routine target = this.targetData(
//                 StringUtil.blankToDefault(this.originalName, "UNNAMED_FUNCTION"));
//         this.preview.text(H2FunctionSqlGenerator.create(target) + ";");
//     }
//
//     /**
//      * 获取目标数据
//      *
//      * @param name 名称
//      * @return 处理结果
//      */
//     private H2Routine targetData(String name) {
//         H2Routine target = new H2Routine();
//         target.setSchema(this.group.schema());
//         target.setName(name);
//         target.setType(this.group.kind().name());
//         target.setDefinition(StringUtil.blankToDefault(this.source.getText().strip(), null));
//         target.setExternalName(StringUtil.blankToDefault(this.method.getTextTrim(), null));
//         target.setDeterministic(this.deterministic.isSelected());
//         return target;
//     }
//
//     /**
//      * 获取function名称
//      *
//      * @return 结果字符串
//      */
//     public String functionName() {
//         return StringUtil.blankToDefault(this.originalName,
//                 this.function == null ? null : this.function.getName());
//     }
//
//     /**
//      * 获取原始值名称
//      *
//      * @return 结果字符串
//      */
//     public String originalName() {
//         return this.originalName;
//     }
//
//     /**
//      * 判断是否为New数据
//      *
//      * @return 是否满足条件
//      */
//     public boolean isNewData() {
//         return this.newData;
//     }
//
//     /**
//      * 判断是否为Unsaved
//      *
//      * @return 是否满足条件
//      */
//     public boolean isUnsaved() {
//         return this.unsaved;
//     }
//
//     /**
//      * 获取schema
//      *
//      * @return 结果字符串
//      */
//     public String schema() {
//         return this.group.schema();
//     }
//
//     /**
//      * 获取Function
//      *
//      * @return 获取到的Function
//      */
//     public H2Routine getFunction() {
//         return this.function;
//     }
//
//     /**
//      * 判断是否为Procedure
//      *
//      * @return 是否满足条件
//      */
//     public boolean isProcedure() {
//         return this.group.kind() == H2RoutineKind.PROCEDURE;
//     }
//
//     /**
//      * 获取数据库Item
//      *
//      * @return 获取到的数据库Item
//      */
//     public ShellH2RootTreeItem getDbItem() {
//         return (ShellH2RootTreeItem) this.group.parent().parent();
//     }
//
//     @Override
//     public void destroy() {
//         if (this.preview != null) {
//             this.preview.destroy();
//         }
//         super.destroy();
//     }
// }
