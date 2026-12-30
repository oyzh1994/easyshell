package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.llm.ShellLLMConnectUtil;
import cn.oyzh.fx.plus.converter.SimpleStringConverter;
import cn.oyzh.fx.plus.gui.text.field.SelectTextFiled;

import java.util.ArrayList;
import java.util.List;

/**
 * LLM会话连接筛选输入框，可搜索
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class LLMSessionConnectFilterTextField extends SelectTextFiled<ShellConnect> {

    /**
     * 全部可选项（含不选选项）
     */
    private List<ShellConnect> allItems;

    /**
     * 不选选项，用于筛选默认会话
     */
    private ShellConnect unselectedItem;

    /**
     * 当前选中的选项
     */
    private ShellConnect selectedOption;

    /**
     * 筛选变更回调
     */
    private Runnable filterChangedHandler;

    /**
     * 设置筛选变更回调
     *
     * @param filterChangedHandler 筛选变更回调
     */
    public void setFilterChangedHandler(Runnable filterChangedHandler) {
        this.filterChangedHandler = filterChangedHandler;
    }

    /**
     * 获取当前选中的连接
     *
     * @return 连接，未选择或不选选项返回null
     */
    public ShellConnect getSelectedConnect() {
        ShellConnect option = this.selectedOption;
        return option == null || option == this.unselectedItem ? null : option;
    }

    /**
     * 是否选中不选选项
     *
     * @return 是否选中
     */
    public boolean isUnselectedSelected() {
        return this.selectedOption == this.unselectedItem;
    }

    @Override
    protected boolean onTextChanged(String newValue) {
        if (!super.onTextChanged(newValue)) {
            return false;
        }
        this.selectedOption = null;
        if (this.allItems == null || this.allItems.isEmpty()) {
            this.notifyFilterChanged();
            return true;
        }
        if (StringUtil.isBlank(newValue)) {
            this.setItemList(this.allItems);
            this.skin().showPopup();
            this.notifyFilterChanged();
            return false;
        }
        List<ShellConnect> filtered = new ArrayList<>();
        for (ShellConnect connect : this.allItems) {
            if (StringUtil.containsIgnoreCase(connect.getName(), newValue)) {
                filtered.add(connect);
            }
        }
        this.setItemList(filtered);
        if (filtered.isEmpty()) {
            this.skin().hidePopup();
        } else {
            this.skin().showPopup();
        }
        this.notifyFilterChanged();
        return true;
    }

    @Override
    public void initNode() {
        if (this.unselectedItem == null) {
            this.unselectedItem = new ShellConnect();
        }
        this.unselectedItem.setName(ShellI18nHelper.shellLlmSessionConnectUnselected());
        List<ShellConnect> items = new ArrayList<>();
        items.add(this.unselectedItem);
        items.addAll(ShellLLMConnectUtil.loadSupportedConnects());
        this.allItems = List.copyOf(items);
        this.setItemList(this.allItems);
        this.skin().setConverter(new SimpleStringConverter<>() {
            @Override
            public String toString(ShellConnect connect) {
                return connect == null ? "" : connect.getName();
            }
        });
        this.selectedItemChanged(item -> {
            this.selectedOption = item;
            this.notifyFilterChanged();
        });
        this.setTipText(ShellI18nHelper.shellLlmSessionConnectFilterTip());
        super.initNode();
    }

    /**
     * 通知筛选变更
     */
    private void notifyFilterChanged() {
        if (this.filterChangedHandler != null) {
            this.filterChangedHandler.run();
        }
    }
}
