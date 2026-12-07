package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.easyshell.driver.ShellDriverVersionItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.table.FXTableCell;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import javafx.beans.property.ReadOnlyObjectWrapper;

/**
 * 已安装版本列表的来源列：远程安装 / 本地导入按界面语言显示。
 *
 * <p>{@link ShellDriverVersionItem#getSourceText()} 返回的是元数据里的原始值
 * （{@code remote} / {@code local}），直接展示会漏掉翻译，所以在单元格里再过一次
 * {@link ShellI18nHelper#driverSource(String)}。</p>
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class ShellDriverVersionSourceTableColumn extends FXTableColumn<ShellDriverVersionItem, String> {

    /**
     * 构造ShellDriverVersionSourceTableColumn实例
     */
    public ShellDriverVersionSourceTableColumn() {
        this.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().getSourceText()));
        this.setCellFactory(column -> new FXTableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                super.setText(empty || item == null ? null : ShellI18nHelper.driverSource(item));
            }
        });
    }
}
