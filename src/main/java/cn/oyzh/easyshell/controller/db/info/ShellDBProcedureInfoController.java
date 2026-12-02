package cn.oyzh.easyshell.controller.db.info;

import cn.oyzh.easyshell.db.info.ShellDBDefinitionInfoData;
import cn.oyzh.easyshell.db.info.ShellDBInfoProvider;
import cn.oyzh.fx.db.sql.DBSqlEditor;
import cn.oyzh.fx.gui.text.area.ReadOnlyTextArea;
import cn.oyzh.fx.gui.text.field.ReadOnlyTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.tab.FixedTab;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

/**
 * 过程信息业务
 * <p>
 * 各方言过程信息页的公共模板，定义、注释、DDL 不存在时不展示对应区域。
 *
 * @author oyzh
 * @since 2026-12-02
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        multipliable = true,
        value = FXConst.FXML_PATH + "db/info/shellDBProcedureInfo.fxml"
)
public class ShellDBProcedureInfoController extends StageController {

    /**
     * 名称
     */
    @FXML
    private ReadOnlyTextField name;

    /**
     * 定义区域
     */
    @FXML
    private FXVBox definitionBox;

    /**
     * 定义
     */
    @FXML
    private DBSqlEditor definition;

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
     * @param provider 过程信息数据提供者
     */
    private void initInfo(ShellDBInfoProvider<ShellDBDefinitionInfoData> provider) {
        ShellDBDefinitionInfoData data = provider.loadInfoData();
        if (data == null) {
            MessageBox.warn(I18nResourceBundle.i18nString(I18nHelper.NOT_FOUND), this.getWindow());
            this.stage.close();
            return;
        }
        this.name.setText(data.getName());
        if (data.hasDefinition()) {
            this.definitionBox.display();
            this.definition.setDialect(data.getDialect());
            this.definition.setText(data.getDefinition());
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
        ShellDBInfoProvider<ShellDBDefinitionInfoData> provider = this.getProp("provider");
        if (provider != null) {
            StageManager.showMask(this.getWindow(), () -> this.initInfo(provider));
        }
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.procedureInfo();
    }

    @Override
    public void destroy() {
        this.definition.destroy();
        this.createDefinition.destroy();
        super.destroy();
    }
}
