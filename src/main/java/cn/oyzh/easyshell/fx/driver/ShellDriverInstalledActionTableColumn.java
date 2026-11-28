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

    public static void setRemoveAction(Consumer<ShellDriverVersionItem> action) {
        ShellDriverInstalledActionTableColumn.removeAction = action;
    }

    public static void setVerifyAction(Consumer<ShellDriverVersionItem> action) {
        ShellDriverInstalledActionTableColumn.verifyAction = action;
    }

    public static void setOpenAction(Consumer<ShellDriverVersionItem> action) {
        ShellDriverInstalledActionTableColumn.openAction = action;
    }

    public ShellDriverInstalledActionTableColumn() {
        this.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        this.setCellFactory(column -> new ActionCell());
    }

    private static final class ActionCell extends FXTableCell<ShellDriverVersionItem, ShellDriverVersionItem> {

        private final FXHBox content = new FXHBox();

        private final FXButton openButton = new FXButton();

        private final FXButton verifyButton = new FXButton();

        private final FXButton removeButton = new FXButton();

        private ActionCell() {
            this.content.setSpacing(6);
            this.content.getStyleClass().add("driver-installed-actions");
            this.openButton.setText(ShellI18nHelper.driverOpen());
            this.openButton.setGraphic(new OpenSVGGlyph());
            this.openButton.getStyleClass().addAll(
                    "driver-button", "driver-button-quiet", "driver-button-compact");
            this.openButton.setOnAction(event -> {
                ShellDriverVersionItem item = this.getTableItem();
                if (openAction != null && item != null) {
                    openAction.accept(item);
                }
            });
            this.verifyButton.setText(ShellI18nHelper.driverTest());
            this.verifyButton.setGraphic(new VerifySVGGlyph());
            this.verifyButton.getStyleClass().addAll("driver-button", "driver-button-compact");
            this.verifyButton.setOnAction(event -> {
                ShellDriverVersionItem item = this.getTableItem();
                if (verifyAction != null && item != null) {
                    verifyAction.accept(item);
                }
            });
            this.removeButton.setText(ShellI18nHelper.driverRemove());
            this.removeButton.setGraphic(new DeleteSVGGlyph());
            this.removeButton.getStyleClass().addAll(
                    "driver-button", "driver-button-danger", "driver-button-compact");
            this.removeButton.setOnAction(event -> {
                ShellDriverVersionItem item = this.getTableItem();
                if (removeAction != null && item != null) {
                    removeAction.accept(item);
                }
            });
            this.content.getChildren().addAll(this.openButton, this.verifyButton, this.removeButton);
            this.setLineHeight(48);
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
