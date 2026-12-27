package cn.oyzh.easyshell.controller.db.info;

import cn.oyzh.easyshell.db.info.ShellInfoIndex;
import cn.oyzh.easyshell.db.info.ShellInfoProvider;
import cn.oyzh.fx.db.sql.DBSqlEditor;
import cn.oyzh.fx.plus.gui.text.area.ReadOnlyTextArea;
import cn.oyzh.fx.plus.gui.text.field.ReadOnlyTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.tab.FixedTab;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

/**
 * 索引信息业务
 * <p>
 * 各方言索引共用本页，字段按数据是否存在决定显示或隐藏。
 *
 * @author oyzh
 * @since 2026-12-09
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        multipliable = true,
        value = FXConst.FXML_PATH + "db/info/shellDBIndexInfo.fxml"
)
/**
 * DB Index Info 控制器。
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class ShellDBIndexInfoController extends StageController {

    /**
     * 名称
     */
    @FXML
    private ReadOnlyTextField name;

    /**
     * 所属表区域
     */
    @FXML
    private FXVBox tableNameBox;

    /**
     * 所属表
     */
    @FXML
    private ReadOnlyTextField tableName;

    /**
     * 索引类型区域
     */
    @FXML
    private FXVBox typeBox;

    /**
     * 索引类型
     */
    @FXML
    private ReadOnlyTextField type;

    /**
     * 访问方式区域
     */
    @FXML
    private FXVBox methodBox;

    /**
     * 访问方式
     */
    @FXML
    private ReadOnlyTextField method;

    /**
     * 索引字段区域
     */
    @FXML
    private FXVBox columnsBox;

    /**
     * 索引字段
     */
    @FXML
    private ReadOnlyTextField columns;

    /**
     * 注释区域
     */
    @FXML
    private FXVBox commentBox;

    /**
     * 注释
     */
    @FXML
    private ReadOnlyTextArea comment;

    /**
     * DDL 页签
     */
    @FXML
    private FixedTab ddlTab;

    /**
     * DDL
     */
    @FXML
    private DBSqlEditor createDefinition;

    /**
     * 初始化信息
     *
     * @param provider 索引信息数据提供者
     */
    private void initInfo(ShellInfoProvider<ShellInfoIndex> provider) {
        ShellInfoIndex data = provider.loadInfoData();
        if (data == null) {
            MessageBox.warn(I18nHelper.notFound(), this.getWindow());
            this.stage.close();
            return;
        }
        this.name.setText(data.getName());
        if (data.hasTableName()) {
            this.tableNameBox.display();
            this.tableName.setText(data.getTableName());
        }
        if (data.hasType()) {
            this.typeBox.display();
            this.type.setText(data.getType());
        }
        if (data.hasMethod()) {
            this.methodBox.display();
            this.method.setText(data.getMethod());
        }
        if (data.hasColumns()) {
            this.columnsBox.display();
            this.columns.setText(data.getColumns());
        }
        if (data.hasComment()) {
            this.commentBox.display();
            this.comment.setText(data.getComment());
        }
        boolean hasDDL = data.hasCreateDefinition();
        this.ddlTab.setDisable(!hasDDL);
        if (hasDDL) {
            this.createDefinition.setDialect(data.getDialect());
            this.createDefinition.setText(data.getCreateDefinition());
        }
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        ShellInfoProvider<ShellInfoIndex> provider = this.getProp("provider");
        if (provider != null) {
            StageManager.showMask(this.getWindow(), () -> this.initInfo(provider));
        }
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.indexInfo();
    }

    @Override
    public void destroy() {
        this.createDefinition.destroy();
        super.destroy();
    }
}
