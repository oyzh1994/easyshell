// 已停用：H2 序列设计页控制器已由公共 ShellDBSequenceDesignTabController 取代。
// 本文件整体保留为注释，仅作历史参考，不再参与编译。
//
// package cn.oyzh.easyshell.tabs.h2.sequence;

// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.easyshell.event.db.sequence.ShellDBSequenceEventUtil;
// import cn.oyzh.easyshell.fx.db.ShellDBEditor;
// import cn.oyzh.easyshell.h2.generator.sequence.H2SequenceSqlGenerator;
// import cn.oyzh.easyshell.h2.ShellH2Client;
// import cn.oyzh.easyshell.h2.object.H2Sequence;
// import cn.oyzh.easyshell.trees.h2.root.ShellH2RootTreeItem;
// import cn.oyzh.easyshell.trees.db.group.ShellDBSequencesTreeItem;
// import cn.oyzh.easyshell.util.ShellI18nHelper;
// import cn.oyzh.fx.db.param.DBSequenceAlertParam;
// import cn.oyzh.fx.db.param.DBSequenceCreateParam;
// import cn.oyzh.fx.plus.tabs.gui.RichTabController;
// import cn.oyzh.fx.plus.field.text.gui.ClearableTextField;
// import cn.oyzh.fx.plus.controls.button.FXCheckBox;
// import cn.oyzh.fx.plus.information.MessageBox;
// import cn.oyzh.fx.plus.node.NodeUtil;
// import cn.oyzh.fx.plus.util.FXUtil;
// import cn.oyzh.fx.plus.window.StageManager;
// import cn.oyzh.i18n.I18nHelper;
// import javafx.fxml.FXML;

// import java.math.BigInteger;
// import java.util.List;
// import cn.oyzh.fx.db.param.DBSequenceSelectParam;

// /**
//  * H2 序列设计器控制器。
//  *
//  * @since 2026-11-29
//  */
// public class ShellH2SequenceDesignTabController extends RichTabController {

//     @FXML
//     private ClearableTextField startValue;

//     @FXML
//     private ClearableTextField minimumValue;

//     @FXML
//     private ClearableTextField maximumValue;

//     @FXML
//     private ClearableTextField increment;

//     @FXML
//     private ClearableTextField cacheSize;

//     @FXML
//     private FXCheckBox cycle;

//     @FXML
//     private ShellDBEditor preview;

//     private ShellDBSequencesTreeItem<ShellH2Client> group;

//     private H2Sequence sequence;

//     private String originalName;

//     private String pendingName;

//     private boolean newData;

//     private boolean unsaved;

//     private boolean initiating;

//     /**
//      * 初始化
//      *
//      * @param sequence 参数
//      * @param group 组
//      */
//     public void init(H2Sequence sequence, ShellDBSequencesTreeItem<ShellH2Client> group) {
//         this.group = group;
//         this.sequence = sequence == null ? new H2Sequence() : sequence;
//         this.sequence.setSchema(group.schema());
//         this.newData = StringUtil.isBlank(this.sequence.getName());
//         this.originalName = this.newData ? null : this.sequence.getName();
//         this.pendingName = this.originalName;
//         this.initiating = true;
//         StageManager.showMask(this.getWindow(), this::initInfo);
//     }

//     /** 重命名后按新名称原地重载：H2 方言按 originalName 查询，需同步更新。 */
//     public void reloadRenamed(String newName) {
//         if (this.sequence == null) {
//             return;
//         }
//         this.sequence.setName(newName);
//         this.originalName = newName;
//         this.pendingName = newName;
//         this.newData = false;
//         this.initInfo();
//     }

//     /**
//      * 初始化信息
//      */
//     private void initInfo() {
//         try {
//             if (!this.newData && this.originalName != null) {
//                 H2Sequence current = this.group.client().selectSequence(new DBSequenceSelectParam(this.group.dbName(), this.group.schema(), this.originalName));
//                 if (current != null) {
//                     this.sequence = current;
//                 }
//             }
//             String currentValue = this.newData ? "1" : this.text(this.sequence.getCurrentVal());
//             this.startValue.setText(currentValue);
//             this.minimumValue.setText(this.text(this.sequence.getMinVal()));
//             this.maximumValue.setText(this.text(this.sequence.getMaxVal()));
//             this.increment.setText(StringUtil.blankToDefault(
//                     this.text(this.sequence.getIncrementBy()), this.newData ? "1" : ""));
//             this.cacheSize.setText(this.text(this.sequence.getCacheSize()));
//             this.cycle.setSelected(this.sequence.isCycle());
//             this.unsaved = this.newData;
//             this.initPreview();
//             this.flushTab();
//         } finally {
//             FXUtil.runPulse(() -> this.initiating = false);
//         }
//     }

//     @Override
//     protected void bindListeners() {
//         super.bindListeners();
//         this.startValue.addTextChangeListener((observable, oldValue, newValue) -> this.changed());
//         this.minimumValue.addTextChangeListener((observable, oldValue, newValue) -> this.changed());
//         this.maximumValue.addTextChangeListener((observable, oldValue, newValue) -> this.changed());
//         this.increment.addTextChangeListener((observable, oldValue, newValue) -> this.changed());
//         this.cacheSize.addTextChangeListener((observable, oldValue, newValue) -> this.changed());
//         this.cycle.selectedChanged((observable, oldValue, newValue) -> this.changed());
//         NodeUtil.nodeOnCtrlS(this.getTab() == null ? null : this.getTab().getContent(), this::save);
//     }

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

//     /**
//      * 保存
//      */
//     @FXML
//     private void save() {
//         StageManager.showMask(this.getWindow(), this::doSave);
//     }

//     /**
//      * 执行保存
//      */
//     private void doSave() {
//         try {
//             String targetName = this.originalName;
//             if (this.newData) {
//                 targetName = MessageBox.prompt(I18nHelper.pleaseInputSequenceName(),
//                         this.pendingName, this.getWindow());
//                 if (targetName == null) {
//                     return;
//                 }
//                 targetName = targetName.trim();
//                 if (StringUtil.isBlank(targetName)) {
//                     MessageBox.warn(I18nHelper.pleaseInputSequenceName(), this.getWindow());
//                     return;
//                 }
//                 this.pendingName = targetName;
//                 if (this.group.client().selectSequence(new DBSequenceSelectParam(this.group.dbName(), this.group.schema(), targetName)) != null) {
//                     MessageBox.warn(ShellI18nHelper.alreadyExists(targetName), this.getWindow());
//                     return;
//                 }
//             }
//             H2Sequence target = this.targetData(targetName);
//             H2SequenceSqlGenerator.validate(target, this.newData ? null : this.sequence);
//             H2Sequence saved;
//             if (this.newData) {
//                 DBSequenceCreateParam<H2Sequence> param = new DBSequenceCreateParam<>(
//                         this.group.dbName(), this.group.schema());
//                 param.setSequence(target);
//                 this.group.client().createSequence(param);
//             } else {
//                 DBSequenceAlertParam<H2Sequence> param = new DBSequenceAlertParam<>(
//                         this.group.dbName(), this.group.schema());
//                 param.setSequence(target);
//                 param.setOriginalSequence(this.sequence);
//                 this.group.client().alertSequence(param);
//             }
//             saved = this.group.client().selectSequence(new DBSequenceSelectParam(this.group.dbName(), this.group.schema(), targetName));
//             this.sequence = saved;
//             this.originalName = targetName;
//             this.pendingName = targetName;
            // 发布新增/结构变更事件，供已打开页面刷新序列缓存
//             if (this.newData) {
//                 ShellDBSequenceEventUtil.sequenceAdded(saved, this.group.parent());
//             } else {
//                 ShellDBSequenceEventUtil.sequenceAlerted(saved, this.group.parent());
//             }
//             this.newData = false;
//             this.unsaved = false;
            // 旧实现：直接刷新序列分组，已改为由新增/结构变更事件驱动（ShellH2TabPane 统一订阅），原文注释保留待清理
//            this.group.reloadChild();
//             this.initInfo();
//         } catch (IllegalArgumentException ex) {
//             MessageBox.warn(ex.getMessage(), this.getWindow());
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         } finally {
//             this.flushTab();
//         }
//     }

//     /**
//      * 刷新
//      */
//     @FXML
//     private void refresh() {
//         if (this.newData) {
//             this.init(new H2Sequence(), this.group);
//             return;
//         }
//         H2Sequence current = this.group.client().selectSequence(new DBSequenceSelectParam(this.group.dbName(), this.group.schema(), this.originalName));
//         if (current == null) {
//             MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
//             return;
//         }
//         this.init(current, this.group);
//     }

//     /**
//      * 初始化Preview
//      */
//     private void initPreview() {
//         String name = StringUtil.blankToDefault(this.originalName,
//                 StringUtil.blankToDefault(this.pendingName, "UNNAMED_SEQUENCE"));
//         H2Sequence target = this.targetData(name);
//         if (this.newData) {
//             this.preview.text(H2SequenceSqlGenerator.create(target) + ";");
//         } else {
//             String original = this.originalName;
//             List<String> scripts = H2SequenceSqlGenerator.alter(original, this.sequence, target);
//             this.preview.text(scripts.isEmpty() ? "-- No changes" : String.join(";\n", scripts) + ";");
//         }
//     }

//     /**
//      * 获取目标数据
//      *
//      * @param name 名称
//      * @return 处理结果
//      */
//     private H2Sequence targetData(String name) {
//         H2Sequence target = new H2Sequence();
//         target.setSchema(this.group.schema());
//         target.setName(name);
//         target.setCurrentVal(H2SequenceSqlGenerator.number(this.startValue.getTextTrim(), "start value"));
//         target.setMinVal(H2SequenceSqlGenerator.number(this.minimumValue.getTextTrim(), "minimum value"));
//         target.setMaxVal(H2SequenceSqlGenerator.number(this.maximumValue.getTextTrim(), "maximum value"));
//         target.setIncrementBy(H2SequenceSqlGenerator.number(this.increment.getTextTrim(), "increment"));
//         target.setCacheSize(H2SequenceSqlGenerator.number(this.cacheSize.getTextTrim(), "cache size"));
//         target.setCycle(this.cycle.isSelected());
//         return target;
//     }

//     /**
//      * 将序列数值转为文本。
//      *
//      * @param value 序列数值
//      * @return 文本，数值为空时返回空串
//      */
//     private String text(BigInteger value) {
//         return value == null ? "" : value.toString();
//     }

//     /**
//      * 获取sequence名称
//      *
//      * @return 结果字符串
//      */
//     public String sequenceName() {
//         return StringUtil.blankToDefault(this.originalName, this.pendingName);
//     }

//     /**
//      * 获取原始值名称
//      *
//      * @return 结果字符串
//      */
//     public String originalName() {
//         return this.originalName;
//     }

//     /**
//      * 判断是否为New数据
//      *
//      * @return 是否满足条件
//      */
//     public boolean isNewData() {
//         return this.newData;
//     }

//     /**
//      * 判断是否为Unsaved
//      *
//      * @return 是否满足条件
//      */
//     public boolean isUnsaved() {
//         return this.unsaved;
//     }

//     /**
//      * 获取schema
//      *
//      * @return 结果字符串
//      */
//     public String schema() {
//         return this.group.schema();
//     }

//     /**
//      * 获取数据库Item
//      *
//      * @return 获取到的数据库Item
//      */
//     public ShellH2RootTreeItem getDbItem() {
//         return (ShellH2RootTreeItem) this.group.parent().parent();
//     }

//     @Override
//     public void destroy() {
//         if (this.preview != null) {
//             this.preview.destroy();
//         }
//         super.destroy();
//     }
// }
