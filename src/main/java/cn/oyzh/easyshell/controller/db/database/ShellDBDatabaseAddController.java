package cn.oyzh.easyshell.controller.db.database;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.event.db.database.ShellDBDatabaseEventUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.ui.DBCharsetComboBox;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.i18n.I18nHelper;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.easyshell.fx.db.ShellDBCollationComboBox;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 统一新增数据库页面。
 * <p>按 {@link DBClient} 暴露的方言能力动态展示字符集、排序规则、所有者、编码、注释等属性，
 * 替代各方言独立的库新增页面。</p>
 *
 * @author oyzh
 * @since 2026-12-25
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "db/database/shellDBDatabaseAdd.fxml"
)
/**
 * DB Database Add 控制器。
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellDBDatabaseAddController extends StageController {

    @FXML
    private ClearableTextField name;

    @FXML
    private FXVBox charsetBox;

    @FXML
    private FXVBox collationBox;

    @FXML
    private FXVBox collationTextBox;

    @FXML
    private FXVBox ownerBox;

    @FXML
    private FXVBox encodingBox;

    @FXML
    private FXVBox commentBox;

    @FXML
    private DBCharsetComboBox charset;

    @FXML
    private ShellDBCollationComboBox collation;

    @FXML
    private ClearableTextField collationText;

    @FXML
    private ClearableTextField owner;

    @FXML
    private ClearableTextField encoding;

    @FXML
    private ClearableTextField comment;

    private ShellDBTreeItem<?, ?> connectItem;

    private DBClient client;

    private final AtomicBoolean submitting = new AtomicBoolean(false);

    /**
     * 添加数据库
     */
    @FXML
    private void add() {
        // 检查库名称
        if (!this.name.validate()) {
            return;
        }
        String dbName = this.name.getTextTrim();
        if (StringUtil.isBlank(dbName)) {
            MessageBox.warn(I18nHelper.pleaseInputName(), this.getWindow());
            return;
        }
        if (!this.submitting.compareAndSet(false, true)) {
            return;
        }
        DBDatabase database = this.client.newDatabase();
        if (database == null) {
            this.submitting.set(false);
            MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
            return;
        }
        database.setName(dbName);
        // 字符集及排序规则
        if (this.client.supportDatabaseCharset()) {
            if (!this.charset.isItemEmpty()) {
                database.setCharset(this.charset.getSelectedItem());
                database.setCollation(this.collation.getSelectedItem());
            }
        } else if (this.client.supportDatabaseCollation()) {
            database.setCollation(this.collationText.getTextTrim());
        }
        // 所有者
        if (this.client.supportDatabaseOwner()) {
            database.setOwner(this.owner.getTextTrim());
        }
        // 编码
        if (this.client.supportDatabaseEncoding()) {
            database.setEncoding(this.encoding.getTextTrim());
        }
        // 注释
        if (this.client.supportDatabaseComment()) {
            database.setComment(this.comment.getTextTrim());
        }
        // TDengine 等数据库创建需要服务端初始化 vnode，耗时较长，放到后台线程并显示遮罩，避免冻结界面
        StageManager.showMask(this.getWindow(), () -> {
            try {
                if (this.client.existDatabase(dbName)) {
                    FXUtil.runWait(() -> MessageBox.warn(ShellI18nHelper.databaseAlreadyExists(dbName), this.getWindow()));
                    return;
                }
                this.client.createDatabase(database);
                FXUtil.runWait(() -> {
                    this.setProp("databaseName", dbName);
                    ShellDBDatabaseEventUtil.databaseAdded(this.connectItem, database);
                    this.closeWindow();
                });
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            } finally {
                this.submitting.set(false);
            }
        });
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.addDatabase();
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        Object item = this.getProp("connectItem");
        if (item == null) {
            item = this.getProp("dbItem");
        }
        this.connectItem = (ShellDBTreeItem<?, ?>) item;
        this.client = this.connectItem.client();

        // 字符集与排序规则
        if (this.client.supportDatabaseCharset()) {
            this.show(charsetBox);
            this.show(collationBox);
            this.charset.init(this.client);
            this.charset.enable();
            this.collation.disable();
            this.charset.selectedItemChanged((observable, oldValue, newValue) -> {
                if (newValue != null) {
                    this.collation.init(newValue, this.client);
                    this.collation.select(0);
                    this.collation.enable();
                } else {
                    this.collation.clearItems();
                    this.collation.disable();
                }
            });
        } else if (this.client.supportDatabaseCollation()) {
            this.show(collationTextBox);
        }
        // 所有者
        if (this.client.supportDatabaseOwner()) {
            this.show(ownerBox);
        }
        // 编码
        if (this.client.supportDatabaseEncoding()) {
            this.show(encodingBox);
        }
        // 注释
        if (this.client.supportDatabaseComment()) {
            this.show(commentBox);
        }

        super.onWindowShown(event);
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    /**
     * 显示动态区块
     *
     * @param box 区块
     */
    private void show(FXVBox box) {
        box.setManaged(true);
        box.setVisible(true);
    }
}
