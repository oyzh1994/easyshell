package cn.oyzh.easyshell.controller.db.info;

import cn.oyzh.easyshell.db.info.ShellInfoProvider;
import cn.oyzh.easyshell.db.info.ShellInfoType;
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
 * 自定义类型信息业务
 * <p>
 * 各方言类型共用本页，创建语句、类型体与依赖按数据是否存在显示。
 *
 * @author oyzh
 * @since 2026-12-09
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        multipliable = true,
        value = FXConst.FXML_PATH + "db/info/shellDBTypeInfo.fxml"
)
/**
 * DB Type Info 控制器。
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class ShellDBTypeInfoController extends StageController {

    /**
     * 名称
     */
    @FXML
    private ReadOnlyTextField name;

    /**
     * 对象类型区域
     */
    @FXML
    private FXVBox objectTypeBox;

    /**
     * 对象类型
     */
    @FXML
    private ReadOnlyTextField objectType;

    /**
     * 创建语句区域
     */
    @FXML
    private FXVBox definitionBox;

    /**
     * 创建语句
     */
    @FXML
    private DBSqlEditor definition;

    /**
     * 类型体区域
     */
    @FXML
    private FXVBox bodyBox;

    /**
     * 类型体
     */
    @FXML
    private DBSqlEditor body;

    /**
     * 依赖区域
     */
    @FXML
    private FXVBox dependenciesBox;

    /**
     * 依赖
     */
    @FXML
    private ReadOnlyTextArea dependencies;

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
     * @param provider 类型信息数据提供者
     */
    private void initInfo(ShellInfoProvider<ShellInfoType> provider) {
        ShellInfoType data = provider.loadInfoData();
        if (data == null) {
            MessageBox.warn(I18nHelper.notFound(), this.getWindow());
            this.stage.close();
            return;
        }
        this.name.setText(data.getName());
        if (data.hasObjectType()) {
            this.objectTypeBox.display();
            this.objectType.setText(data.getObjectType());
        }
        if (data.hasDefinition()) {
            this.definitionBox.display();
            this.definition.setDialect(data.getDialect());
            this.definition.setText(data.getDefinition());
        }
        if (data.hasBodyDefinition()) {
            this.bodyBox.display();
            this.body.setDialect(data.getDialect());
            this.body.setText(data.getBodyDefinition());
        }
        if (data.hasDependencies()) {
            this.dependenciesBox.display();
            this.dependencies.setText(data.getDependencies());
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
        ShellInfoProvider<ShellInfoType> provider = this.getProp("provider");
        if (provider != null) {
            StageManager.showMask(this.getWindow(), () -> this.initInfo(provider));
        }
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.typeInfo();
    }

    @Override
    public void destroy() {
        this.definition.destroy();
        this.body.destroy();
        this.createDefinition.destroy();
        super.destroy();
    }
}
