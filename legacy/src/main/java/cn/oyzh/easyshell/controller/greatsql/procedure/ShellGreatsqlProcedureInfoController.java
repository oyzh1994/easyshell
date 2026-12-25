// 已停用：本页面已由公共信息页 cn.oyzh.easyshell.controller.db.info.ShellDBProcedureInfoController 取代，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.controller.greatsql.procedure;
//
//import cn.oyzh.easyshell.greatsql.object.GreatsqlProcedure;
//import cn.oyzh.easyshell.trees.greatsql.database.ShellGreatsqlDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.db.object.ShellDBProcedureTreeItem;
//import cn.oyzh.fx.editor.incubator.Editor;
//import cn.oyzh.fx.plus.area.text.gui.ReadOnlyTextArea;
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
// * greatsql过程信息业务
// *
// * @author oyzh
// * @since 2025-11-21
// */
//@StageAttribute(
//        stageStyle = FXStageStyle.EXTENDED,
//        modality = Modality.APPLICATION_MODAL,
//        value = FXConst.FXML_PATH + "greatsql/procedure/shellGreatsqlProcedureInfo.fxml"
//)
//public class ShellGreatsqlProcedureInfoController extends StageController {
//
//    /**
//     * 名称
//     */
//    @FXML
//    private ReadOnlyTextField name;
//
//    /**
//     * 注释
//     */
//    @FXML
//    private ReadOnlyTextArea comment;
//
//    /**
//     * 定义
//     */
//    @FXML
//    private Editor definition;
//
//    /**
//     * ddl
//     */
//    @FXML
//    private Editor createDefinition;
//
//    /**
//     * 过程节点
//     */
//    private ShellDBProcedureTreeItem<ShellGreatsqlClient> treeItem;
//
//    /**
//     * 初始化信息
//     */
//    private void initInfo() {
//        ShellGreatsqlDatabaseTreeItem dbItem = this.treeItem.dbItem();
//        GreatsqlProcedure procedure = dbItem.selectProcedure(this.treeItem.procedureName());
//        this.name.setText(procedure.getName());
//        this.comment.setText(procedure.getComment());
//        this.definition.setText(procedure.getDefinition());
//        this.createDefinition.setText(procedure.getCreateDefinition());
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
//        return I18nHelper.procedureInfo();
//    }
//
//    @Override
//    public void destroy() {
//        this.definition.destroy();
//        this.createDefinition.destroy();
//        super.destroy();
//    }
//}
