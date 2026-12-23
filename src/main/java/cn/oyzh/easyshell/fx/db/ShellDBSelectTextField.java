package cn.oyzh.easyshell.fx.db;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.plus.gui.text.field.SelectTextFiled;
import cn.oyzh.fx.plus.converter.SimpleStringConverter;
import cn.oyzh.fx.plus.util.FXUtil;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import cn.oyzh.i18n.I18nHelper;

/**
 * 数据库对象可搜索选择输入框。
 * <p>
 * 输入关键字时实时过滤候选项，点击候选项即可选中；用于外键设计页的
 * 被引用模式/库与被引用表，替代只能逐项展开的下拉框。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class ShellDBSelectTextField extends SelectTextFiled<String> {

    /**
     * 全部候选（未过滤）
     */
    private List<String> items = new ArrayList<>();

    /**
     * 按关键字过滤候选项。
     *
     * @param items   全部候选
     * @param keyword 输入关键字
     * @return 过滤结果
     */
    public static List<String> filterItems(Collection<String> items, String keyword) {
        if (CollectionUtil.isEmpty(items)) {
            return new ArrayList<>();
        }
        String search = StringUtil.blankToDefault(keyword, "").trim().toLowerCase(Locale.ROOT);
        if (search.isEmpty()) {
            return new ArrayList<>(items);
        }
        return items.stream()
                .filter(item -> item != null && item.toLowerCase(Locale.ROOT).contains(search))
                .toList();
    }

    @Override
    protected boolean onTextChanged(String newValue) {
        if (!super.onTextChanged(newValue)) {
            return false;
        }
        List<String> filtered = filterItems(this.items, newValue);
        this.setItemList(filtered);
        if (this.isFocused()) {
            if (filtered.isEmpty()) {
                this.skin().hidePopup();
            } else {
                this.skin().showPopup();
            }
        }
        return true;
    }

    /**
     * 获取全部候选（未过滤）。
     *
     * @return 候选名称
     */
    public List<String> getAllItems() {
        return new ArrayList<>(this.items);
    }

    /**
     * 设置候选对象列表。
     *
     * @param items 候选名称
     */
    public void setItems(Collection<String> items) {
        this.items = items == null ? new ArrayList<>() : new ArrayList<>(items);
        FXUtil.runWait(() -> this.setItemList(this.items));
    }

    /**
     * 选中指定对象；候选中不存在时仅回填文本。
     *
     * @param item 对象名称
     */
    public void selectItemQuiet(String item) {
        FXUtil.runWait(() -> {
            if (StringUtil.isNotBlank(item) && this.items.contains(item)) {
                this.selectItem(item);
            } else {
                this.text(StringUtil.blankToDefault(item, ""));
            }
        });
    }

    @Override
    public void initNode() {
        this.setTipText(I18nHelper.pleaseInputContent());
        this.setItemList(new ArrayList<>());
        this.skin().setConverter(new SimpleStringConverter<String>() {
            @Override
            public String toString(String value) {
                return value == null ? "" : value;
            }
        });
        super.initNode();
    }
}
