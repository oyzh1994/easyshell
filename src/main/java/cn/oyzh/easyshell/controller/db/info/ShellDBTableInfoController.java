package cn.oyzh.easyshell.controller.db.info;

import cn.oyzh.easyshell.db.info.ShellDBInfoProvider;
import cn.oyzh.easyshell.db.info.ShellDBTableInfoData;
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
 * 表信息业务
 * <p>
 * 各方言表信息页的公共模板，字段按数据是否存在决定显示或隐藏。
 *
 * @author oyzh
 * @since 2026-12-02
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        multipliable = true,
        value = FXConst.FXML_PATH + "db/info/shellDBTableInfo.fxml"
)
public class ShellDBTableInfoController extends StageController {

    /**
     * 名称
     */
    @FXML
    private ReadOnlyTextField name;

    /**
     * 存储引擎区域
     */
    @FXML
    private FXVBox engineBox;

    /**
     * 存储引擎
     */
    @FXML
    private ReadOnlyTextField engine;

    /**
     * 字符集区域
     */
    @FXML
    private FXVBox charsetBox;

    /**
     * 字符集
     */
    @FXML
    private ReadOnlyTextField charset;

    /**
     * 排序方式区域
     */
    @FXML
    private FXVBox collationBox;

    /**
     * 排序方式
     */
    @FXML
    private ReadOnlyTextField collation;

    /**
     * 行格式区域
     */
    @FXML
    private FXVBox rowFormatBox;

    /**
     * 行格式
     */
    @FXML
    private ReadOnlyTextField rowFormat;

    /**
     * 自动递增区域
     */
    @FXML
    private FXVBox autoIncrementBox;

    /**
     * 自动递增
     */
    @FXML
    private ReadOnlyTextField autoIncrement;

    /**
     * 表空间区域
     */
    @FXML
    private FXVBox tableSpaceBox;

    /**
     * 表空间
     */
    @FXML
    private ReadOnlyTextField tableSpace;

    /**
     * 表类型区域
     */
    @FXML
    private FXVBox typeBox;

    /**
     * 表类型
     */
    @FXML
    private ReadOnlyTextField type;

    /**
     * 无 rowid 区域
     */
    @FXML
    private FXVBox withoutRowidBox;

    /**
     * 无 rowid
     */
    @FXML
    private ReadOnlyTextField withoutRowid;

    /**
     * 严格表区域
     */
    @FXML
    private FXVBox strictBox;

    /**
     * 严格表
     */
    @FXML
    private ReadOnlyTextField strict;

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
     * @param provider 表信息数据提供者
     */
    private void initInfo(ShellDBInfoProvider<ShellDBTableInfoData> provider) {
        ShellDBTableInfoData data = provider.loadInfoData();
        if (data == null) {
            MessageBox.warn(I18nResourceBundle.i18nString(I18nHelper.NOT_FOUND), this.getWindow());
            this.stage.close();
            return;
        }
        this.name.setText(data.getName());
        if (data.hasEngine()) {
            this.engineBox.display();
            this.engine.setText(data.getEngine());
        }
        if (data.hasCharset()) {
            this.charsetBox.display();
            this.charset.setText(data.getCharset());
        }
        if (data.hasCollation()) {
            this.collationBox.display();
            this.collation.setText(data.getCollation());
        }
        if (data.hasRowFormat()) {
            this.rowFormatBox.display();
            this.rowFormat.setText(data.getRowFormat());
        }
        if (data.hasAutoIncrement()) {
            this.autoIncrementBox.display();
            this.autoIncrement.setText(data.getAutoIncrement());
        }
        if (data.hasTableSpace()) {
            this.tableSpaceBox.display();
            this.tableSpace.setText(data.getTableSpace());
        }
        if (data.hasType()) {
            this.typeBox.display();
            this.type.setText(data.getType());
        }
        if (data.hasWithoutRowid()) {
            this.withoutRowidBox.display();
            this.withoutRowid.setText(data.getWithoutRowid());
        }
        if (data.hasStrict()) {
            this.strictBox.display();
            this.strict.setText(data.getStrict());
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
        ShellDBInfoProvider<ShellDBTableInfoData> provider = this.getProp("provider");
        if (provider != null) {
            StageManager.showMask(this.getWindow(), () -> this.initInfo(provider));
        }
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.tableInfo();
    }

    @Override
    public void destroy() {
        this.createDefinition.destroy();
        super.destroy();
    }
}
