package cn.oyzh.easyshell.controller.db.database;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.event.db.database.ShellDBDatabaseEventUtil;
import cn.oyzh.easyshell.fx.db.ShellDBCollationComboBox;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.ui.DBCharsetComboBox;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.ReadOnlyTextField;
import cn.oyzh.i18n.I18nHelper;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

/**
 * 统一编辑数据库页面。
 * <p>按 {@link DBClient} 暴露的方言能力动态展示各属性，仅提交发生变更的属性。</p>
 *
 * @author oyzh
 * @since 2026-12-25
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "db/database/shellDBDatabaseUpdate.fxml"
)
/**
 * DB Database Update 控制器。
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellDBDatabaseUpdateController extends StageController {

    @FXML
    private ReadOnlyTextField name;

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
    private ReadOnlyTextField collationText;

    @FXML
    private ClearableTextField owner;

    @FXML
    private ReadOnlyTextField encoding;

    @FXML
    private ClearableTextField comment;

    private DBDatabase database;

    private ShellDBTreeItem<?, ?> dbItem;

    private DBClient client;

    /**
     * 保存数据库
     */
    @FXML
    private void save() {
        try {
            DBDatabase target = this.client.newDatabase();
            if (target == null) {
                MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
                return;
            }
            target.setName(this.database.getName());
            boolean changed = false;
            // 字符集、排序规则
            if (this.client.supportDatabaseCharset()) {
                String charset = this.charset.getSelectedItem();
                if (!StringUtil.equalsIgnoreCase(charset, this.database.getCharset())) {
                    target.setCharset(charset);
                    changed = true;
                }
                String collation = this.collation.getSelectedItem();
                if (!StringUtil.equalsIgnoreCase(collation, this.database.getCollation())) {
                    target.setCollation(collation);
                    changed = true;
                }
            }
            // 所有者
            if (this.client.supportDatabaseOwner()) {
                String owner = this.owner.getTextTrim();
                if (!StringUtil.equals(owner, StringUtil.blankToDefault(this.database.getOwner(), ""))) {
                    target.setOwner(owner);
                    changed = true;
                }
            }
            // 注释（不支持修改的方言仅展示）
            if (this.client.supportDatabaseComment() && this.client.supportDatabaseCommentUpdate()) {
                String comment = StringUtil.blankToDefault(this.comment.getTextTrim(), "");
                if (!StringUtil.equals(comment, StringUtil.blankToDefault(this.database.getComment(), ""))) {
                    target.setComment(comment);
                    changed = true;
                }
            }
            // 无变更
            if (!changed) {
                this.closeWindow();
                return;
            }
            if (this.client.alterDatabase(target)) {
                // 回写最新数据
                if (target.getCharset() != null) {
                    this.database.setCharset(target.getCharset());
                }
                if (target.getCollation() != null) {
                    this.database.setCollation(target.getCollation());
                }
                if (this.client.supportDatabaseOwner() && target.getOwner() != null) {
                    this.database.setOwner(target.getOwner());
                }
                if (this.client.supportDatabaseCommentUpdate() && target.hasOriginalData("comment")) {
                    this.database.setComment(target.getComment());
                }
                this.database.commitCurrentData();
                ShellDBDatabaseEventUtil.databaseUpdated(this.dbItem, this.database);
                this.closeWindow();
            } else {
                MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.updateDatabase();
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        this.database = this.getProp("database");
        Object item = this.getProp("dbItem");
        if (item == null) {
            item = this.getProp("connectItem");
        }
        this.dbItem = (ShellDBTreeItem<?, ?>) item;
        this.client = this.dbItem.client();

        this.name.setText(this.database.getName());
        // 字符集与排序规则
        if (this.client.supportDatabaseCharset()) {
            this.show(charsetBox);
            this.show(collationBox);
            this.charset.init(this.client);
            this.charset.select(this.database.getCharset());
            this.collation.init(this.database.getCharset(), this.client);
            this.collation.select(this.database.getCollation());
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
            this.collationText.setText(StringUtil.blankToDefault(this.database.getCollation(), ""));
        }
        // 所有者
        if (this.client.supportDatabaseOwner()) {
            this.show(ownerBox);
            this.owner.setText(StringUtil.blankToDefault(this.database.getOwner(), ""));
        }
        // 编码（只读展示）
        if (this.client.supportDatabaseEncoding()) {
            this.show(encodingBox);
            this.encoding.setText(StringUtil.blankToDefault(this.database.getEncoding(), ""));
        }
        // 注释
        if (this.client.supportDatabaseComment()) {
            this.show(commentBox);
            this.comment.setText(StringUtil.blankToDefault(this.database.getComment(), ""));
            if (!this.client.supportDatabaseCommentUpdate()) {
                this.comment.setDisable(true);
            }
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