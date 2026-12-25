// 已停用：本页面已由公共信息页 cn.oyzh.easyshell.controller.db.info.ShellDBFunctionInfoController 取代，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.controller.greatsql.function;
//
//import cn.oyzh.easyshell.greatsql.object.GreatsqlFunction;
//import cn.oyzh.easyshell.trees.greatsql.database.ShellGreatsqlDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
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
// * greatsql函数信息业务
// *
// * @author oyzh
// * @since 2025-11-21
// */
//@StageAttribute(
//        stageStyle = FXStageStyle.EXTENDED,
//        modality = Modality.APPLICATION_MODAL,
//        value = FXConst.FXML_PATH + "greatsql/function/shellGreatsqlFunctionInfo.fxml"
//)
//public class ShellGreatsqlFunctionInfoController extends StageController {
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
//     * 函数节点
//     */
//    private ShellDBFunctionTreeItem<ShellGreatsqlClient> treeItem;
//
//    /**
//     * 初始化信息
//     */
//    private void initInfo() {
//        ShellGreatsqlDatabaseTreeItem dbItem = this.treeItem.dbItem();
//        GreatsqlFunction function = dbItem.selectFunction(this.treeItem.functionName());
//        this.name.setText(function.getName());
//        this.comment.setText(function.getComment());
//        this.definition.setText(function.getDefinition());
//        this.createDefinition.setText(function.getCreateDefinition());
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
//        return I18nHelper.functionInfo();
//    }
//
//    @Override
//    public void destroy() {
//        this.definition.destroy();
//        this.createDefinition.destroy();
//        super.destroy();
//    }
//}
