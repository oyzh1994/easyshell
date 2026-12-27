package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.easyshell.driver.ShellDriverItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.database.InstallSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.ListSVGGlyph;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.table.FXTableCell;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Pos;
import javafx.scene.layout.Region;

import java.util.function.Consumer;

/**
 * 驱动列表的操作列。
 *
 * <p>按钮：安装/升级（未安装是安装，已装但版本与清单不一致是升级，点击后打开安装页
 * 并预选该驱动，默认版本为清单声明的版本）、列表（打开该驱动已安装版本的明细，
 * 在那里做打开 / 验证 / 移除）。安装按钮不按安装状态置灰。</p>
 *
 * <p>批量「一键升级」放在页面顶部工具栏，不占用行内操作列。</p>
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class ShellDriverActionTableColumn extends FXTableColumn<ShellDriverItem, ShellDriverItem> {

    private static Consumer<ShellDriverItem> installAction;

    private static Consumer<ShellDriverItem> listAction;

    /**
     * 设置InstallAction。
     *
     * @param action 参数 action。
     */
    public static void setInstallAction(Consumer<ShellDriverItem> action) {
        ShellDriverActionTableColumn.installAction = action;
    }

    /**
     * 设置列表Action。
     *
     * @param action 参数 action。
     */
    public static void setListAction(Consumer<ShellDriverItem> action) {
        ShellDriverActionTableColumn.listAction = action;
    }

    /**
     * 构造ShellDriverActionTableColumn实例
     */
    public ShellDriverActionTableColumn() {
        this.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        this.setCellFactory(column -> new ActionCell());
    }

    private static final class ActionCell extends FXTableCell<ShellDriverItem, ShellDriverItem> {

        private final FXHBox content = new FXHBox();

        private final FXButton installButton = new FXButton();

        private final FXButton listButton = new FXButton();

        /**
         * 构造ActionCell实例
         */
        private ActionCell() {
            this.content.setSpacing(8);
            this.content.setAlignment(Pos.CENTER_LEFT);
            this.content.getStyleClass().add("driver-installed-actions");
            this.content.setMinWidth(Region.USE_PREF_SIZE);
            this.installButton.setGraphic(new InstallSVGGlyph());
            this.installButton.getStyleClass().addAll("driver-button", "driver-button-compact");
            this.installButton.setMinWidth(Region.USE_PREF_SIZE);
            this.installButton.setMaxWidth(Region.USE_PREF_SIZE);
            this.installButton.setOnAction(event -> {
                ShellDriverItem item = this.getTableItem();
                if (installAction != null && item != null) {
                    installAction.accept(item);
                }
            });
            this.listButton.setText(ShellI18nHelper.driverVersionList());
            // 这里是「已安装版本列表」，用列表图标；盾牌是验证，语义对不上
            this.listButton.setGraphic(new ListSVGGlyph());
            this.listButton.getStyleClass().addAll(
                    "driver-button", "driver-button-quiet", "driver-button-compact");
            this.listButton.setMinWidth(Region.USE_PREF_SIZE);
            this.listButton.setMaxWidth(Region.USE_PREF_SIZE);
            this.listButton.setOnAction(event -> {
                ShellDriverItem item = this.getTableItem();
                if (listAction != null && item != null) {
                    listAction.accept(item);
                }
            });
            this.content.getChildren().addAll(
                    this.installButton, this.listButton);
            this.setLineHeight(44);
        }

        @Override
        protected void updateItem(ShellDriverItem item, boolean empty) {
            super.updateItem(item, empty);
            super.setText(null);
            if (empty || item == null) {
                super.setGraphic(null);
                return;
            }
            this.installButton.setText(item.getActionText());
            // 装哪个版本写在提示里，省得还要去「要求版本」列对照
            this.installButton.setTipText(item.getActionText() + " " + item.getRequiredText());
            // 装过与否都允许再点：想重装、想换版本由用户自己把控；
            // 只有不能再从仓库下载的驱动（本地导入的自定义驱动）才没有安装入口
            this.installButton.setDisable(!item.isInstallable());
            // 没装过也能打开列表，看到空列表同样是有效信息
            this.listButton.setDisable(false);
            super.setGraphic(this.content);
            this.initLineHeight();
        }
    }
}
