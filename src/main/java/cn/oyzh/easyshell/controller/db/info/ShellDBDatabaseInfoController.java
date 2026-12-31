package cn.oyzh.easyshell.controller.db.info;

import cn.oyzh.easyshell.db.info.ShellInfoDatabase;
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
 * 数据库信息业务
 * <p>
 * 各方言数据库信息页的公共模板，字段按数据是否存在决定显示或隐藏。
 *
 * @author oyzh
 * @since 2026-12-09
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        multipliable = true,
        value = FXConst.FXML_PATH + "db/info/shellDBDatabaseInfo.fxml"
)
/**
 * DB Database Info 控制器。
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class ShellDBDatabaseInfoController extends StageController {

    /**
     * 名称
     */
    @FXML
    private ReadOnlyTextField name;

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
     * 排序规则区域
     */
    @FXML
    private FXVBox collationBox;

    /**
     * 排序规则
     */
    @FXML
    private ReadOnlyTextField collation;

    /**
     * 拥有者区域
     */
    @FXML
    private FXVBox ownerBox;

    /**
     * 拥有者
     */
    @FXML
    private ReadOnlyTextField owner;

    /**
     * 编码区域
     */
    @FXML
    private FXVBox encodingBox;

    /**
     * 编码
     */
    @FXML
    private ReadOnlyTextField encoding;

    /**
     * 版本区域
     */
    @FXML
    private FXVBox versionBox;

    /**
     * 版本
     */
    @FXML
    private ReadOnlyTextField version;

    /**
     * 文件路径区域
     */
    @FXML
    private FXVBox filePathBox;

    /**
     * 文件路径
     */
    @FXML
    private ReadOnlyTextField filePath;

    /**
     * 文件大小区域
     */
    @FXML
    private FXVBox sizeBox;

    /**
     * 文件大小
     */
    @FXML
    private ReadOnlyTextField size;

    /**
     * 用户区域
     */
    @FXML
    private FXVBox userBox;

    /**
     * 用户
     */
    @FXML
    private ReadOnlyTextField user;

    /**
     * 模式区域
     */
    @FXML
    private FXVBox schemaBox;

    /**
     * 模式
     */
    @FXML
    private ReadOnlyTextField schema;

    /**
     * 产品区域
     */
    @FXML
    private FXVBox productBox;

    /**
     * 产品
     */
    @FXML
    private ReadOnlyTextField product;

    /**
     * 其它属性区域
     */
    @FXML
    private FXVBox detailsBox;

    /**
     * 其它属性
     */
    @FXML
    private ReadOnlyTextArea details;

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
     * @param provider 数据库信息数据提供者
     */
    private void initInfo(ShellInfoProvider<ShellInfoDatabase> provider) {
        ShellInfoDatabase data = provider.loadInfoData();
        if (data == null) {
            MessageBox.warn(I18nHelper.notFound(), this.getWindow());
            this.stage.close();
            return;
        }
        this.name.text(data.getName());
        if (data.hasCharset()) {
            this.charsetBox.display();
            this.charset.text(data.getCharset());
        }
        if (data.hasCollation()) {
            this.collationBox.display();
            this.collation.text(data.getCollation());
        }
        if (data.hasOwner()) {
            this.ownerBox.display();
            this.owner.text(data.getOwner());
        }
        if (data.hasEncoding()) {
            this.encodingBox.display();
            this.encoding.text(data.getEncoding());
        }
        if (data.hasVersion()) {
            this.versionBox.display();
            this.version.text(data.getVersion());
        }
        if (data.hasFilePath()) {
            this.filePathBox.display();
            this.filePath.text(data.getFilePath());
        }
        if (data.hasSize()) {
            this.sizeBox.display();
            this.size.text(data.getSize());
        }
        if (data.hasUser()) {
            this.userBox.display();
            this.user.text(data.getUser());
        }
        if (data.hasSchema()) {
            this.schemaBox.display();
            this.schema.text(data.getSchema());
        }
        if (data.hasProduct()) {
            this.productBox.display();
            this.product.text(data.getProduct());
        }
        if (data.hasDetails()) {
            this.detailsBox.display();
            this.details.text(data.getDetails());
        }
        if (data.hasComment()) {
            this.commentBox.display();
            this.comment.text(data.getComment());
        }
        boolean hasDDL = data.hasCreateDefinition();
        this.ddlTab.disable(!hasDDL);
        if (hasDDL) {
            this.createDefinition.setDialect(data.getDialect());
            this.createDefinition.text(data.getCreateDefinition());
        }
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        ShellInfoProvider<ShellInfoDatabase> provider = this.getProp("provider");
        if (provider != null) {
            StageManager.showMask(this.getWindow(), () -> this.initInfo(provider));
        }
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.databaseInfo();
    }

    @Override
    public void destroy() {
        this.createDefinition.destroy();
        super.destroy();
    }
}
