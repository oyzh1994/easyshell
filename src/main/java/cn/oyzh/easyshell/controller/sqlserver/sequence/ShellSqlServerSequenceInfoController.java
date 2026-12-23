// 已停用：本页面已由公共信息页 cn.oyzh.easyshell.controller.db.info.ShellDBSequenceInfoController 取代，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.controller.sqlserver.sequence;
//
//import cn.oyzh.easyshell.sqlserver.object.SqlServerSequence;
//import cn.oyzh.easyshell.trees.sqlserver.schema.ShellSqlServerSchemaTreeItem;
//import cn.oyzh.easyshell.trees.sqlserver.sequence.ShellSqlServerSequenceTreeItem;
//import cn.oyzh.fx.editor.incubator.Editor;
//import cn.oyzh.fx.plus.field.text.gui.ReadOnlyTextField;
//import cn.oyzh.fx.plus.FXConst;
//import cn.oyzh.fx.plus.controller.StageController;
//import cn.oyzh.fx.plus.window.FXStageStyle;
//import cn.oyzh.fx.plus.window.StageAttribute;
//import cn.oyzh.fx.plus.window.StageManager;
//import cn.oyzh.i18n.I18nHelper;
//import javafx.fxml.FXML;
//import javafx.stage.Modality;
//import javafx.stage.WindowEvent;
//
///**
// * sqlserver序列信息业务
// *
// * @author oyzh
// * @since 2025-11-21
// */
//@StageAttribute(
//        stageStyle = FXStageStyle.EXTENDED,
//        modality = Modality.APPLICATION_MODAL,
//        value = FXConst.FXML_PATH + "sqlserver/sequence/shellSqlServerSequenceInfo.fxml"
//)
//public class ShellSqlServerSequenceInfoController extends StageController {
//
//    /**
//     * 名称
//     */
//    @FXML
//    private ReadOnlyTextField name;
//
//    /**
//     * 最小值
//     */
//    @FXML
//    private ReadOnlyTextField minVal;
//
//    /**
//     * 最大值
//     */
//    @FXML
//    private ReadOnlyTextField maxVal;
//
//    /**
//     * 当前值
//     */
//    @FXML
//    private ReadOnlyTextField currentVal;
//
//    /**
//     * 递增值
//     */
//    @FXML
//    private ReadOnlyTextField incrementBy;
//
//    /**
//     * 饱序
//     */
//    @FXML
//    private ReadOnlyTextField order;
//
//    /**
//     * 循环
//     */
//    @FXML
//    private ReadOnlyTextField cycle;
//
//    /**
//     * ddl
//     */
//    @FXML
//    private Editor createDefinition;
//
//    /**
//     * 序列节点
//     */
//    private ShellSqlServerSequenceTreeItem treeItem;
//
//    /**
//     * 初始化信息
//     */
//    private void initInfo() {
//        ShellSqlServerSchemaTreeItem dbItem = this.treeItem.dbItem();
//        SqlServerSequence sequence = dbItem.selectSequence(this.treeItem.sequenceName());
//        this.name.setText(sequence.getName());
//        if (sequence.getMinVal() != null) {
//            this.minVal.setText(sequence.getMinVal() + "");
//        }
//        if (sequence.getMaxVal() != null) {
//            this.maxVal.setText(sequence.getMaxVal() + "");
//        }
//        if (sequence.getCurrentVal() != null) {
//            this.currentVal.setText(sequence.getCurrentVal() + "");
//        }
//        if (sequence.getIncrementBy() != null) {
//            this.incrementBy.setText(sequence.getIncrementBy() + "");
//        }
//        this.order.setText(sequence.isOrder() ? "Y" : "N");
//        this.cycle.setText(sequence.isCycle() ? "Y" : "N");
//        this.createDefinition.setText(sequence.getCreateDefinition());
//    }
//
//    @Override
//    public void onWindowShown(WindowEvent event) {
//        super.onWindowShown(event);
//        this.treeItem = this.getProp("item");
//        StageManager.showMask(this.getWindow(), this::initInfo);
//        this.stage.hideOnEscape();
//    }
//
//    @Override
//    public String getViewTitle() {
//        return I18nHelper.sequenceInfo();
//    }
//
//    @Override
//    public void destroy() {
//        this.createDefinition.destroy();
//        super.destroy();
//    }
//}
