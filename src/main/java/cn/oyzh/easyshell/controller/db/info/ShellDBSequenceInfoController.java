package cn.oyzh.easyshell.controller.db.info;

import cn.oyzh.easyshell.db.info.ShellDBInfoProvider;
import cn.oyzh.easyshell.db.info.ShellDBSequenceInfoData;
import cn.oyzh.fx.db.sql.DBSqlEditor;
import cn.oyzh.fx.gui.text.field.ReadOnlyTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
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
 * 序列信息业务
 * <p>
 * 各方言序列信息页的公共模板，数值字段为空时保持空展示。
 *
 * @author oyzh
 * @since 2026-12-02
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        multipliable = true,
        value = FXConst.FXML_PATH + "db/info/shellDBSequenceInfo.fxml"
)
public class ShellDBSequenceInfoController extends StageController {

    /**
     * 名称
     */
    @FXML
    private ReadOnlyTextField name;

    /**
     * 最小值
     */
    @FXML
    private ReadOnlyTextField minVal;

    /**
     * 最大值
     */
    @FXML
    private ReadOnlyTextField maxVal;

    /**
     * 当前值
     */
    @FXML
    private ReadOnlyTextField currentVal;

    /**
     * 递增值
     */
    @FXML
    private ReadOnlyTextField incrementBy;

    /**
     * 排序
     */
    @FXML
    private ReadOnlyTextField order;

    /**
     * 循环
     */
    @FXML
    private ReadOnlyTextField cycle;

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
     * @param provider 序列信息数据提供者
     */
    private void initInfo(ShellDBInfoProvider<ShellDBSequenceInfoData> provider) {
        ShellDBSequenceInfoData data = provider.loadInfoData();
        if (data == null) {
            MessageBox.warn(I18nResourceBundle.i18nString(I18nHelper.NOT_FOUND), this.getWindow());
            this.stage.close();
            return;
        }
        this.name.setText(data.getName());
        if (data.hasMinVal()) {
            this.minVal.setText(data.getMinVal());
        }
        if (data.hasMaxVal()) {
            this.maxVal.setText(data.getMaxVal());
        }
        if (data.hasCurrentVal()) {
            this.currentVal.setText(data.getCurrentVal());
        }
        if (data.hasIncrementBy()) {
            this.incrementBy.setText(data.getIncrementBy());
        }
        this.order.setText(data.getOrder());
        this.cycle.setText(data.getCycle());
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
        ShellDBInfoProvider<ShellDBSequenceInfoData> provider = this.getProp("provider");
        if (provider != null) {
            StageManager.showMask(this.getWindow(), () -> this.initInfo(provider));
        }
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.sequenceInfo();
    }

    @Override
    public void destroy() {
        this.createDefinition.destroy();
        super.destroy();
    }
}
