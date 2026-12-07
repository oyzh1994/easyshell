package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.easyshell.driver.ShellDriverItem;
import cn.oyzh.fx.plus.controls.table.FXTableView;

/**
 * 统一驱动列表：JDBC 驱动与协议驱动在同一个表里展示。
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class ShellDriverUnifiedTableView extends FXTableView<ShellDriverItem> {

    {
        this.setFixedCellSize(48);
        this.getStyleClass().add("driver-table");
    }
}
