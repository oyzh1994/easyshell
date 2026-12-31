package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.easyshell.llm.provider.LLMProvider;
import cn.oyzh.easyshell.store.llm.LLMProviderStore;
import cn.oyzh.fx.plus.controls.table.FXTableCell;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import cn.oyzh.fx.plus.controls.toggle.FXToggleSwitch;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.util.Callback;

/**
 * LLM 供应商当前使用状态列。
 *
 * @author oyzh
 * @since 2026-10-31
 */
public class LLMProviderActiveTableColumn extends FXTableColumn<LLMProvider, LLMProvider> {

    /**
     * 构造LLMProviderActiveTableColumn实例
     */
    public LLMProviderActiveTableColumn() {
        this.cellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        this.cellFactory(this.cellFactory());
    }

    @Override
    protected Callback<TableColumn<LLMProvider, LLMProvider>, TableCell<LLMProvider, LLMProvider>> cellFactory() {
        return column -> new ActiveCell();
    }

    private static final class ActiveCell extends FXTableCell<LLMProvider, LLMProvider> {

        private final FXToggleSwitch toggleSwitch = new FXToggleSwitch();

        private LLMProvider provider;

        private boolean updating;

        /**
         * 构造ActiveCell实例
         */
        private ActiveCell() {
            this.toggleSwitch.text(null);
            this.toggleSwitch.selectedChanged((observable, oldValue, newValue) -> {
                if (this.updating || this.provider == null) {
                    return;
                }
                boolean success = newValue
                        ? LLMProviderStore.INSTANCE.activate(this.provider)
                        : LLMProviderStore.INSTANCE.deactivate(this.provider);
                if (!success) {
                    this.updating = true;
                    this.toggleSwitch.selected(oldValue);
                    this.updating = false;
                    return;
                }
                TableView<LLMProvider> tableView = this.getTableView();
                if (tableView != null) {
                    if (newValue) {
                        String uid = this.provider.getUid();
                        for (LLMProvider provider : tableView.getItems()) {
                            provider.setActive(uid.equals(provider.getUid()));
                        }
                    }
                    tableView.refresh();
                }
            });
        }

        @Override
        protected void updateItem(LLMProvider item, boolean empty) {
            super.updateItem(item, empty);
            super.text(null);
            if (empty || item == null) {
                this.provider = null;
                super.graphic(null);
                return;
            }
            this.provider = item;
            this.updating = true;
            this.toggleSwitch.selected(item.isActive());
            this.updating = false;
            super.graphic(this.toggleSwitch);
        }
    }
}
