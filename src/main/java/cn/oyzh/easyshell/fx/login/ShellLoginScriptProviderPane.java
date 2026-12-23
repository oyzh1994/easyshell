package cn.oyzh.easyshell.fx.login;

import cn.oyzh.easyshell.domain.ShellLoginScript;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.ShellViewFactory;
import cn.oyzh.fx.plus.gui.svg.glyph.AddSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.DeleteSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.EditSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.MoveDownSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.MoveUpSVGGlyph;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * 连接表单中的登录脚本配置面板。
 *
 * <p>各协议连接表单通过 {@link #getItems()} / {@link #setItems(List)} 读写登录脚本列表，
 * 登录脚本保存在连接扩展字段中，终端打开时由登录脚本管理器自动匹配并发送。</p>
 *
 * @author oyzh
 * @since 2026-12-21
 */
public class ShellLoginScriptProviderPane extends FXVBox {

    private final ShellLoginScriptTableView scriptTableView = new ShellLoginScriptTableView();

    /**
     * 构造登录脚本配置面板
     */
    public ShellLoginScriptProviderPane() {
        this.setFlexWidth("100%");
        this.setFlexHeight("100%");

        AddSVGGlyph add = new AddSVGGlyph();
        add.setOnMousePrimaryClicked(event -> this.addScript());
        EditSVGGlyph edit = new EditSVGGlyph();
        edit.setOnMousePrimaryClicked(event -> this.updateScript());
        DeleteSVGGlyph delete = new DeleteSVGGlyph();
        delete.setOnMousePrimaryClicked(event -> this.deleteScript());
        MoveUpSVGGlyph moveUp = new MoveUpSVGGlyph();
        moveUp.setOnMousePrimaryClicked(event -> this.moveScriptUp());
        MoveDownSVGGlyph moveDown = new MoveDownSVGGlyph();
        moveDown.setOnMousePrimaryClicked(event -> this.moveScriptDown());
        FXHBox toolbar = new FXHBox();
        toolbar.setRealHeight(30);
        toolbar.getChildren().addAll(add, edit, delete, moveUp, moveDown);
        HBox.setMargin(add, new Insets(7, 0, 0, 30));
        for (int i = 1; i < toolbar.getChildren().size(); i++) {
            HBox.setMargin(toolbar.getChildren().get(i), new Insets(7, 0, 0, 5));
        }
        VBox.setMargin(toolbar, new Insets(10, 0, 0, 0));

        this.scriptTableView.setFlexWidth("100% - 50");
        this.scriptTableView.setFlexHeight("100% - 50");
        this.scriptTableView.getColumns().addAll(
                this.column("patternDisplay", "shell.loginScript.pattern", 200, false),
                this.column("contentDisplay", "shell.loginScript.content", 0, true),
                this.column("sendEnterStatus", "shell.loginScript.sendEnter", 100, false),
                this.column("enabledStatus", "base.status", 100, false));
        VBox.setMargin(this.scriptTableView, new Insets(7, 0, 0, 30));

        this.getChildren().addAll(toolbar, this.scriptTableView);
    }

    /**
     * 构造表格列。
     *
     * @param valueName  值字段
     * @param i18nKey    标题i18n键
     * @param prefWidth  固定宽度，0表示自适应
     * @param flex       是否自适应
     * @return 表格列
     */
    private FXTableColumn column(String valueName, String i18nKey, double prefWidth, boolean flex) {
        FXTableColumn column = new FXTableColumn();
        column.setValueName(valueName);
        column.setText(I18nResourceBundle.i18nString(i18nKey));
        if (flex) {
            column.setFlexWidth("100% - 415");
        } else {
            column.setPrefWidth(prefWidth);
        }
        return column;
    }

    /**
     * 登录脚本列表
     *
     * @return 登录脚本列表
     */
    public ObservableList<ShellLoginScript> getItems() {
        return this.scriptTableView.getItems();
    }

    /**
     * 回填登录脚本列表
     *
     * @param scripts 登录脚本列表
     */
    public void setItems(List<ShellLoginScript> scripts) {
        this.scriptTableView.setItem(scripts);
    }

    /**
     * 打开添加登录脚本窗口
     */
    private void addScript() {
        StageAdapter adapter = ShellViewFactory.addLoginScript(this.window());
        if (adapter == null) {
            return;
        }
        ShellLoginScript script = adapter.getProp("loginScript");
        if (script != null) {
            this.scriptTableView.addItem(script);
        }
    }

    /**
     * 编辑选中登录脚本
     */
    private void updateScript() {
        ShellLoginScript script = this.scriptTableView.getSelectedItem();
        if (script == null) {
            return;
        }
        StageAdapter adapter = ShellViewFactory.updateLoginScript(script, this.window());
        if (adapter == null) {
            return;
        }
        if (adapter.getProp("loginScript") != null) {
            this.scriptTableView.refresh();
        }
    }

    /**
     * 删除选中登录脚本
     */
    private void deleteScript() {
        ShellLoginScript script = this.scriptTableView.getSelectedItem();
        if (script == null || !MessageBox.confirm(ShellI18nHelper.confirmDeleteLoginScript(), this.window())) {
            return;
        }
        this.scriptTableView.removeSelectedItem();
    }

    /**
     * 上移登录脚本
     */
    private void moveScriptUp() {
        TableViewUtil.moveUp(this.scriptTableView);
        this.scriptTableView.refresh();
    }

    /**
     * 下移登录脚本
     */
    private void moveScriptDown() {
        TableViewUtil.moveDown(this.scriptTableView);
        this.scriptTableView.refresh();
    }

    /**
     * 当前窗口
     *
     * @return 窗口
     */
    private javafx.stage.Window window() {
        return this.getScene() == null ? null : this.getScene().getWindow();
    }
}
