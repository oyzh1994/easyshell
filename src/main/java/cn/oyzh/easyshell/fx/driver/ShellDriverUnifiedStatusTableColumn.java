package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.easyshell.driver.ShellDriverItem;
import cn.oyzh.fx.plus.controls.table.FXTableCell;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import javafx.beans.property.ReadOnlyObjectWrapper;

/**
 * 统一驱动列表的状态列：已安装 / 未安装 / 需升级用不同颜色区分。
 *
 * <p>旧 JDBC 列表的 {@link ShellDriverStatusTableColumn} 带「当前版本」副行，
 * 新版把版本单独成列，这里只留状态本身。</p>
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class ShellDriverUnifiedStatusTableColumn extends FXTableColumn<ShellDriverItem, ShellDriverItem> {

    /**
     * 构造ShellDriverUnifiedStatusTableColumn实例
     */
    public ShellDriverUnifiedStatusTableColumn() {
        this.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        this.setCellFactory(column -> new StatusCell());
    }

    private static final class StatusCell extends FXTableCell<ShellDriverItem, ShellDriverItem> {

        @Override
        protected void updateItem(ShellDriverItem item, boolean empty) {
            super.updateItem(item, empty);
            super.setText(null);
            this.getStyleClass().removeAll(
                    "driver-state-installed", "driver-state-missing",
                    "driver-state-upgrade", "driver-state-invalid");
            if (empty || item == null) {
                return;
            }
            super.setText(item.getStatusText());
            switch (item.getStatus()) {
                case INSTALLED -> this.getStyleClass().add("driver-state-installed");
                case MISSING -> this.getStyleClass().add("driver-state-missing");
                case UPGRADE -> this.getStyleClass().add("driver-state-upgrade");
                case INVALID -> this.getStyleClass().add("driver-state-invalid");
            }
        }
    }
}
