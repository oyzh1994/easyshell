package cn.oyzh.easyshell.fx.jump;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.store.ShellJumpConfigStore;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.ShellViewFactory;
import cn.oyzh.fx.plus.gui.svg.glyph.AddHostSVGGlyph;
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
import java.util.List;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * 连接表单中的跳板机配置面板。
 *
 * <p>把主机/跳板的添加、编辑、删除、排序集中在一处，
 * 各协议连接表单只通过 {@link #getItems()} / {@link #setItems(ObservableList)} 读写配置。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ShellJumpProviderPane extends FXVBox {

    private final ShellJumpTableView jumpTableView = new ShellJumpTableView();

    /**
     * 新增页添加主机时不需要当前连接，修改页要把当前连接带进主机表单。
     */
    private ShellConnect connect;

    /**
     * 修改连接页在删除跳板时同步删除已保存的跳板配置。
     */
    private boolean deleteFromStore;

    private final ShellJumpConfigStore jumpConfigStore = ShellJumpConfigStore.INSTANCE;

    /**
     * 构造ShellJumpProviderPane实例
     */
    public ShellJumpProviderPane() {
        this.setFlexWidth("100%");
        this.setFlexHeight("100%");

        AddHostSVGGlyph addHost = new AddHostSVGGlyph();
        addHost.setOnMousePrimaryClicked(event -> this.addHost());
        AddSVGGlyph addJump = new AddSVGGlyph();
        addJump.setOnMousePrimaryClicked(event -> this.addJump());
        EditSVGGlyph editJump = new EditSVGGlyph();
        editJump.setOnMousePrimaryClicked(event -> this.updateJump());
        DeleteSVGGlyph deleteJump = new DeleteSVGGlyph();
        deleteJump.setOnMousePrimaryClicked(event -> this.deleteJump());
        MoveUpSVGGlyph moveUp = new MoveUpSVGGlyph();
        moveUp.setOnMousePrimaryClicked(event -> this.moveJumpUp());
        MoveDownSVGGlyph moveDown = new MoveDownSVGGlyph();
        moveDown.setOnMousePrimaryClicked(event -> this.moveJumpDown());
        FXHBox toolbar = new FXHBox();
        toolbar.setRealHeight(30);
        toolbar.getChildren().addAll(addHost, addJump, editJump, deleteJump, moveUp, moveDown);
        HBox.setMargin(addHost, new Insets(7, 0, 0, 30));
        for (int i = 1; i < toolbar.getChildren().size(); i++) {
            HBox.setMargin(toolbar.getChildren().get(i), new Insets(7, 0, 0, 5));
        }
        VBox.setMargin(toolbar, new Insets(10, 0, 0, 0));

        this.jumpTableView.setFlexWidth("100% - 50");
        this.jumpTableView.setFlexHeight("100% - 50");
        this.jumpTableView.getColumns().addAll(
                this.column("name", "base.name", 150, false),
                this.column("host", "base.host", 0, true),
                this.column("port", "base.port", 100, false),
                this.column("enabledStatus", "base.status", 100, false));
        VBox.setMargin(this.jumpTableView, new Insets(7, 0, 0, 30));

        this.getChildren().addAll(toolbar, this.jumpTableView);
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
            column.setFlexWidth("100% - 365");
        } else {
            column.setPrefWidth(prefWidth);
        }
        return column;
    }

    /**
     * 设置当前连接，添加主机时带入已有连接信息。
     *
     * @param connect 连接信息
     */
    public void setConnect(ShellConnect connect) {
        this.connect = connect;
    }

    /**
     * 设置删除跳板时是否同步删除已保存配置。
     *
     * @param value 是否删除存储记录
     */
    public void setDeleteFromStore(boolean value) {
        this.deleteFromStore = value;
    }

    /**
     * 跳板配置列表。
     *
     * @return 跳板配置列表
     */
    public ObservableList<ShellJumpConfig> getItems() {
        return this.jumpTableView.getItems();
    }

    /**
     * 回填跳板配置。
     *
     * @param items 跳板配置
     */
    public void setItems(List<ShellJumpConfig> items) {
        this.jumpTableView.setItem(items);
    }

    /**
     * 打开添加主机窗口。
     */
    private void addHost() {
        StageAdapter adapter = ShellViewFactory.addHost(this.connect, this.window());
        this.appendJump(adapter);
    }

    /**
     * 打开添加跳板窗口。
     */
    private void addJump() {
        this.appendJump(ShellViewFactory.addJump(this.window()));
    }

    /**
     * 把窗口返回的跳板配置追加到列表。
     *
     * @param adapter 窗口
     */
    private void appendJump(StageAdapter adapter) {
        if (adapter == null) {
            return;
        }
        ShellJumpConfig jumpConfig = adapter.getProp("jumpConfig");
        if (jumpConfig != null) {
            this.jumpTableView.addItem(jumpConfig);
            this.jumpTableView.updateOrder();
        }
    }

    /**
     * 编辑选中跳板。
     */
    private void updateJump() {
        ShellJumpConfig config = this.jumpTableView.getSelectedItem();
        if (config == null) {
            return;
        }
        StageAdapter adapter = ShellViewFactory.updateJump(config, this.window());
        if (adapter == null) {
            return;
        }
        if (adapter.getProp("jumpConfig") != null) {
            this.jumpTableView.refresh();
            this.jumpTableView.updateOrder();
        }
    }

    /**
     * 删除选中跳板。
     */
    private void deleteJump() {
        ShellJumpConfig config = this.jumpTableView.getSelectedItem();
        if (config == null || !MessageBox.confirm(ShellI18nHelper.confirmDeleteJumpHost(config.getName()), this.window())) {
            return;
        }
        this.jumpTableView.removeSelectedItem();
        if (this.deleteFromStore) {
            this.jumpConfigStore.delete(config);
        }
        this.jumpTableView.updateOrder();
    }

    /**
     * 上移跳板。
     */
    private void moveJumpUp() {
        TableViewUtil.moveUp(this.jumpTableView);
        this.jumpTableView.refresh();
        this.jumpTableView.updateOrder();
    }

    /**
     * 下移跳板。
     */
    private void moveJumpDown() {
        TableViewUtil.moveDown(this.jumpTableView);
        this.jumpTableView.refresh();
        this.jumpTableView.updateOrder();
    }

    /**
     * 当前窗口。
     *
     * @return 窗口
     */
    private javafx.stage.Window window() {
        return this.getScene() == null ? null : this.getScene().getWindow();
    }
}
