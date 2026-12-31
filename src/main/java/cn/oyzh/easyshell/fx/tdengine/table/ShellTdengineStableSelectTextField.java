package cn.oyzh.easyshell.fx.tdengine.table;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.plus.gui.text.field.SelectTextFiled;

import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * TDengine 超级表名称可搜索选择框。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellTdengineStableSelectTextField extends SelectTextFiled<String> {

    /**
     * 全部超级表名称
     */
    private List<String> stables = List.of();

    /**
     * 设置超级表候选列表
     *
     * @param stables 超级表列表
     */
    public void setStables(Collection<String> stables) {
        this.stables = stables == null ? List.of() : List.copyOf(stables);
        this.setItemList(this.stables);
    }

    /**
     * 获取全部超级表名称
     *
     * @return 超级表列表
     */
    public List<String> getStables() {
        return this.stables;
    }

    /**
     * 按关键字过滤超级表
     *
     * @param stables 超级表列表
     * @param keyword 关键字
     * @return 过滤结果
     */
    public static List<String> filterStables(Collection<String> stables, String keyword) {
        if (CollectionUtil.isEmpty(stables)) {
            return List.of();
        }
        String search = StringUtil.blankToDefault(keyword, "").trim().toLowerCase(Locale.ROOT);
        if (search.isEmpty()) {
            return List.copyOf(stables);
        }
        return stables.stream()
                .filter(item -> item.toLowerCase(Locale.ROOT).contains(search))
                .toList();
    }

    @Override
    protected boolean onTextChanged(String newValue) {
        boolean changed = super.onTextChanged(newValue);
        if (!changed) {
            return false;
        }
        List<String> filtered = filterStables(this.stables, newValue);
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
}
