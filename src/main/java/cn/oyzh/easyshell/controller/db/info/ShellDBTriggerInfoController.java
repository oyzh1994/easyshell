package cn.oyzh.easyshell.controller.db.info;

import cn.oyzh.easyshell.db.info.ShellInfoProvider;
import cn.oyzh.easyshell.db.info.ShellInfoTrigger;
import cn.oyzh.fx.db.sql.DBSqlEditor;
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
 * 触发器信息业务
 * <p>
 * 各方言触发器共用本页，触发策略、主体与创建定义按数据是否存在显示。
 *
 * @author oyzh
 * @since 2026-12-09
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        multipliable = true,
        value = FXConst.FXML_PATH + "db/info/shellDBTriggerInfo.fxml"
)
/**
 * DB Trigger Info 控制器。
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class ShellDBTriggerInfoController extends StageController {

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
     * 触发策略区域
     */
    @FXML
    private FXVBox policyBox;

    /**
     * 触发策略
     */
    @FXML
    private ReadOnlyTextField policy;

    /**
     * 主体区域
     */
    @FXML
    private FXVBox definitionBox;

    /**
     * 主体
     */
    @FXML
    private DBSqlEditor definition;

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
     * @param provider 触发器信息数据提供者
     */
    private void initInfo(ShellInfoProvider<ShellInfoTrigger> provider) {
        ShellInfoTrigger data = provider.loadInfoData();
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
        if (data.hasPolicy()) {
            this.policyBox.display();
            this.policy.setText(data.getPolicy());
        }
        if (data.hasDefinition()) {
            this.definitionBox.display();
            this.definition.setDialect(data.getDialect());
            this.definition.setText(data.getDefinition());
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
        ShellInfoProvider<ShellInfoTrigger> provider = this.getProp("provider");
        if (provider != null) {
            StageManager.showMask(this.getWindow(), () -> this.initInfo(provider));
        }
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.triggerInfo();
    }

    @Override
    public void destroy() {
        this.definition.destroy();
        this.createDefinition.destroy();
        super.destroy();
    }
}
