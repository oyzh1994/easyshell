// 已停用：本页面已由公共信息页 cn.oyzh.easyshell.controller.db.info.ShellDBViewInfoController 取代，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.controller.db2.view;
//
//import cn.oyzh.easyshell.db2.object.Db2View;
//import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
//import cn.oyzh.easyshell.trees.db2.view.ShellDb2ViewTreeItem;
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
// * db2视图信息业务
// *
// * @author oyzh
// * @since 2025-11-21
// */
//@StageAttribute(
//        stageStyle = FXStageStyle.EXTENDED,
//        modality = Modality.APPLICATION_MODAL,
//        value = FXConst.FXML_PATH + "db2/view/shellDb2ViewInfo.fxml"
//)
//public class ShellDb2ViewInfoController extends StageController {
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
//     * 视图节点
//     */
//    private ShellDb2ViewTreeItem treeItem;
//
//    /**
//     * 初始化信息
//     */
//    private void initInfo() {
//        ShellDb2SchemaTreeItem dbItem = this.treeItem.dbItem();
//        Db2View view = dbItem.selectView(this.treeItem.viewName());
//        this.name.setText(view.getName());
//        this.comment.setText(view.getComment());
//        this.definition.setText(view.getDefinition());
//        this.createDefinition.setText(view.getCreateDefinition());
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
//        return I18nHelper.viewInfo();
//    }
//
////    @Override
////    public void destroy() {
////        this.definition.destroy();
////        this.createDefinition.destroy();
////        super.destroy();
////    }
//}
