package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.table.FXTableCell;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import javafx.beans.property.SimpleStringProperty;

import java.util.Locale;

/**
 * 驱动安装状态列。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDriverStatusTableColumn extends FXTableColumn<JdbcDriver, String> {

    /**
     * 构造ShellDriverStatusTableColumn实例
     */
    public ShellDriverStatusTableColumn() {
        this.setCellValueFactory(data -> {
            JdbcDriver driver = data.getValue();
            if (driver == null || driver.isCustom()) {
                return new SimpleStringProperty(ShellI18nHelper.driverSource("local"));
            }
            return new SimpleStringProperty(localize(driver.getStatusText()));
        });
        this.setCellFactory(column -> new StatusCell());
    }

    /**
     * 获取localize
     *
     * @param status 状态
     * @return 结果字符串
     */
    private static String localize(String status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case "INSTALLED" -> ShellI18nHelper.driverStatus("installed");
            case "MISSING" -> ShellI18nHelper.driverStatus("missing");
            default -> status.toLowerCase(Locale.ROOT);
        };
    }

    private static final class StatusCell extends FXTableCell<JdbcDriver, String> {

        private final FXVBox content = new FXVBox();

        private final FXLabel statusLabel = new FXLabel();

        private final FXLabel versionLabel = new FXLabel();

        /**
         * 构造StatusCell实例
         */
        private StatusCell() {
            this.content.setSpacing(3);
            this.content.getStyleClass().add("driver-status-cell");
            this.versionLabel.getStyleClass().add("driver-current-version");
            this.content.getChildren().addAll(this.statusLabel, this.versionLabel);
            this.setLineHeight(58);
        }

        @Override
        protected void updateItem(String item, boolean empty) {
            super.updateItem(item, empty);
            super.setText(null);
            JdbcDriver driver = this.getTableItem();
            if (empty || StringUtil.isBlank(item) || driver == null) {
                super.setGraphic(null);
                return;
            }
            this.statusLabel.text(item);
            this.statusLabel.getStyleClass().setAll("driver-status-pill");
            this.versionLabel.setVisible(driver.isInstalled() && !driver.isCustom());
            this.versionLabel.setManaged(this.versionLabel.isVisible());
            if (driver.isCustom()) {
                this.statusLabel.getStyleClass().add("driver-status-local");
            } else if (driver.isInstalled()) {
                this.statusLabel.getStyleClass().add("driver-status-installed");
                this.versionLabel.text(driver.getCurrentVersion());
            } else {
                this.statusLabel.getStyleClass().add("driver-status-missing");
            }
            super.setGraphic(this.content);
            this.initLineHeight();
        }
    }
}
