package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.easyshell.driver.ShellDriverItem;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.table.FXTableCell;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import javafx.beans.property.ReadOnlyObjectWrapper;

/**
 * 统一驱动列表的标签列。
 *
 * <p>只显示协议标签（jdbc、s3、http、redis 等）——协议才是决定依赖闭包的单位；
 * 厂商（MinIO、COS、OSS、OBS 等）只是同一协议的后端，不显示成标签，否则一行里
 * 出现五个标签，看不出这个驱动到底服务哪个协议。</p>
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class ShellDriverTagTableColumn extends FXTableColumn<ShellDriverItem, ShellDriverItem> {

    /**
     * 构造ShellDriverTagTableColumn实例
     */
    public ShellDriverTagTableColumn() {
        this.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        this.setCellFactory(column -> new TagCell());
    }

    private static final class TagCell extends FXTableCell<ShellDriverItem, ShellDriverItem> {

        private final FXHBox content = new FXHBox();

        /**
         * 构造TagCell实例
         */
        private TagCell() {
            this.content.setSpacing(4);
            this.content.getStyleClass().add("driver-protocol-tags");
        }

        @Override
        protected void updateItem(ShellDriverItem item, boolean empty) {
            super.updateItem(item, empty);
            super.setText(null);
            this.content.getChildren().clear();
            if (empty || item == null) {
                super.setGraphic(null);
                return;
            }
            for (String protocol : item.getTags()) {
                FXLabel tag = new FXLabel(protocol);
                tag.getStyleClass().add("driver-protocol-tag");
                this.content.getChildren().add(tag);
            }
            super.setGraphic(this.content);
            this.initLineHeight();
        }
    }
}
