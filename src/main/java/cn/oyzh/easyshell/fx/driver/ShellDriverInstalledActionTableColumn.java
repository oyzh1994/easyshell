package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.easyshell.driver.ShellDriverVersionItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.gui.svg.glyph.ApplySVGGlyph;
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
 * 驱动版本列表操作列：设为默认、打开、验证、移除。
 *
 * <p>协议驱动一次只接得一套 jar，「装了三个版本」并不是三个都能同时用，所以这里
 * 把「用哪一个」变成一个显式动作：<b>设为默认</b>。当前生效的那一行按钮置灰并显示
 * 「默认」，避免用户重复点击；还没装的版本也行——点了会先下载再设为默认。</p>
 *
 * <p>打开 / 验证 / 移除只对已安装的版本有意义，未安装时直接隐藏（而不是置灰），
 * 免得一行里点哪个都报错。</p>
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDriverInstalledActionTableColumn extends FXTableColumn<ShellDriverVersionItem, ShellDriverVersionItem> {

    private static Consumer<ShellDriverVersionItem> defaultAction;

    private static Consumer<ShellDriverVersionItem> removeAction;

    private static Consumer<ShellDriverVersionItem> verifyAction;

    private static Consumer<ShellDriverVersionItem> openAction;

    /**
     * 设置「设为默认」动作。
     *
     * @param action 参数
     */
    public static void setDefaultAction(Consumer<ShellDriverVersionItem> action) {
        ShellDriverInstalledActionTableColumn.defaultAction = action;
    }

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

        private final FXButton defaultButton = new FXButton();

        private final FXButton openButton = new FXButton();

        private final FXButton verifyButton = new FXButton();

        private final FXButton removeButton = new FXButton();

        /**
         * 构造ActionCell实例
         */
        private ActionCell() {
            this.content.setSpacing(6);
            this.content.addClass("driver-installed-actions");
            this.content.setMinWidth(Region.USE_PREF_SIZE);

            this.defaultButton.setGraphic(new ApplySVGGlyph());
            this.defaultButton.addClass("driver-button", "driver-button-compact");
            this.defaultButton.setMinWidth(Region.USE_PREF_SIZE);
            this.defaultButton.setMaxWidth(Region.USE_PREF_SIZE);
            this.defaultButton.setOnAction(event -> {
                ShellDriverVersionItem item = this.getTableItem();
                if (defaultAction != null && item != null) {
                    defaultAction.accept(item);
                }
            });

            this.openButton.setText(ShellI18nHelper.driverOpen());
            this.openButton.setGraphic(new OpenSVGGlyph());
            this.openButton.addClass(
                    "driver-button", "driver-button-quiet", "driver-button-compact");
            this.openButton.setMinWidth(Region.USE_PREF_SIZE);
            this.openButton.setMaxWidth(Region.USE_PREF_SIZE);
            this.openButton.setOnAction(event -> {
                ShellDriverVersionItem item = this.getTableItem();
                if (openAction != null && item != null) {
                    openAction.accept(item);
                }
            });

            this.verifyButton.setText(ShellI18nHelper.driverTest());
            this.verifyButton.setGraphic(new VerifySVGGlyph());
            this.verifyButton.addClass("driver-button", "driver-button-compact");
            this.verifyButton.setMinWidth(Region.USE_PREF_SIZE);
            this.verifyButton.setMaxWidth(Region.USE_PREF_SIZE);
            this.verifyButton.setOnAction(event -> {
                ShellDriverVersionItem item = this.getTableItem();
                if (verifyAction != null && item != null) {
                    verifyAction.accept(item);
                }
            });

            this.removeButton.setText(ShellI18nHelper.driverRemove());
            this.removeButton.setGraphic(new DeleteSVGGlyph());
            this.removeButton.addClass(
                    "driver-button", "driver-button-danger", "driver-button-compact");
            this.removeButton.setMinWidth(Region.USE_PREF_SIZE);
            this.removeButton.setMaxWidth(Region.USE_PREF_SIZE);
            this.removeButton.setOnAction(event -> {
                ShellDriverVersionItem item = this.getTableItem();
                if (removeAction != null && item != null) {
                    removeAction.accept(item);
                }
            });

            this.content.addChild(this.defaultButton, this.openButton,
                    this.verifyButton, this.removeButton);
            this.setLineHeight(44);
        }

        @Override
        protected void updateItem(ShellDriverVersionItem item, boolean empty) {
            super.updateItem(item, empty);
            super.setText(null);
            if (empty || item == null) {
                super.setGraphic(null);
                return;
            }
            boolean protocol = item.isProtocol();
            boolean installed = item.isInstalled();
            // 「设为默认」只对协议驱动有意义：JDBC 早就按连接隔离加载，每连接各用各的
            this.setShown(this.defaultButton, protocol);
            if (protocol) {
                this.defaultButton.setText(item.isDefault()
                        ? ShellI18nHelper.driverDefault() : ShellI18nHelper.driverSetDefault());
                // 已经是生效版本就没得再设，置灰比隐藏好——用户能看出「这个正在用」
                this.defaultButton.setDisable(item.isDefault());
            }
            // 没装的版本只有「设为默认」（会先下载）可点
            this.setShown(this.openButton, installed);
            this.setShown(this.verifyButton, installed);
            this.setShown(this.removeButton, installed);
            super.setGraphic(this.content);
            this.initLineHeight();
        }

        /**
         * 显示或隐藏按钮，同时把占位一起去掉（只 setVisible 会留一块空白）。
         *
         * @param button 按钮
         * @param shown  是否显示
         */
        private void setShown(FXButton button, boolean shown) {
            button.setVisible(shown);
            button.setManaged(shown);
        }
    }
}
