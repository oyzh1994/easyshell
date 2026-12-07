package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.easyshell.driver.ShellDriverVersionItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.gui.svg.glyph.DeleteSVGGlyph;
import cn.oyzh.fx.gui.svg.glyph.OpenSVGGlyph;
import cn.oyzh.fx.gui.svg.glyph.database.VerifySVGGlyph;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.table.FXTableCell;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.layout.Region;

import java.util.function.Consumer;

/**
 * 已安装驱动列表操作列：移除与验证该版本。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDriverInstalledActionTableColumn extends FXTableColumn<ShellDriverVersionItem, ShellDriverVersionItem> {

    private static Consumer<ShellDriverVersionItem> removeAction;

    private static Consumer<ShellDriverVersionItem> verifyAction;

    private static Consumer<ShellDriverVersionItem> openAction;

    /**
     * 设置移除Action
     *
     * @param action 参数
     */
    public static void setRemoveAction(Consumer<ShellDriverVersionItem> action) {
        ShellDriverInstalledActionTableColumn.removeAction = action;
    }

    /**
     * 设置VerifyAction
     *
     * @param action 参数
     */
    public static void setVerifyAction(Consumer<ShellDriverVersionItem> action) {
        ShellDriverInstalledActionTableColumn.verifyAction = action;
    }

    /**
     * 设置OpenAction
     *
     * @param action 参数
     */
    public static void setOpenAction(Consumer<ShellDriverVersionItem> action) {
        ShellDriverInstalledActionTableColumn.openAction = action;
    }

    /**
     * 构造ShellDriverInstalledActionTableColumn实例
     */
    public ShellDriverInstalledActionTableColumn() {
        this.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        this.setCellFactory(column -> new ActionCell());
    }

    private static final class ActionCell extends FXTableCell<ShellDriverVersionItem, ShellDriverVersionItem> {

        private final FXHBox content = new FXHBox();

        /**
         * 构造ActionCell实例
         */
        private ActionCell() {
            this.content.setSpacing(6);
            this.content.addClass("driver-installed-actions");
            this.content.setMinWidth(Region.USE_PREF_SIZE);
            FXButton openButton = new FXButton();
            openButton.setText(ShellI18nHelper.driverOpen());
            openButton.setGraphic(new OpenSVGGlyph());
            openButton.addClass(
                    "driver-button", "driver-button-quiet", "driver-button-compact");
            openButton.setMinWidth(Region.USE_PREF_SIZE);
            openButton.setMaxWidth(Region.USE_PREF_SIZE);
            openButton.setOnAction(event -> {
                ShellDriverVersionItem item = this.getTableItem();
                if (openAction != null && item != null) {
                    openAction.accept(item);
                }
            });
            FXButton verifyButton = new FXButton();
            verifyButton.setText(ShellI18nHelper.driverTest());
            verifyButton.setGraphic(new VerifySVGGlyph());
            verifyButton.addClass("driver-button", "driver-button-compact");
            verifyButton.setMinWidth(Region.USE_PREF_SIZE);
            verifyButton.setMaxWidth(Region.USE_PREF_SIZE);
            verifyButton.setOnAction(event -> {
                ShellDriverVersionItem item = this.getTableItem();
                if (verifyAction != null && item != null) {
                    verifyAction.accept(item);
                }
            });
            FXButton removeButton = new FXButton();
            removeButton.setText(ShellI18nHelper.driverRemove());
            removeButton.setGraphic(new DeleteSVGGlyph());
            removeButton.addClass(
                    "driver-button", "driver-button-danger", "driver-button-compact");
            removeButton.setMinWidth(Region.USE_PREF_SIZE);
            removeButton.setMaxWidth(Region.USE_PREF_SIZE);
            removeButton.setOnAction(event -> {
                ShellDriverVersionItem item = this.getTableItem();
                if (removeAction != null && item != null) {
                    removeAction.accept(item);
                }
            });
            this.content.addChild(openButton, verifyButton, removeButton);
            this.setLineHeight(44);
        }

        @Override
        protected void updateItem(ShellDriverVersionItem item, boolean empty) {
            super.updateItem(item, empty);
            super.setText(null);
            if (empty || item == null) {
                super.setGraphic(null);
            } else {
                super.setGraphic(this.content);
                this.initLineHeight();
            }
        }
    }
}
