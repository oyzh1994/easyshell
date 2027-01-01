package cn.oyzh.easyshell.fx.dragonfly;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.store.dragonfly.DragonflyKeyFilterHistoryStore;
import cn.oyzh.fx.plus.controls.popup.SearchHistoryPopup;

import java.util.List;

/**
 * dragonfly键过滤历史弹窗
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyKeyFilterHistoryPopup extends SearchHistoryPopup {

    /**
     * 过滤历史储存
     */
    private final DragonflyKeyFilterHistoryStore historyStore = DragonflyKeyFilterHistoryStore.INSTANCE;

    @Override
    public List<String> getHistories() {
        List<String> list = this.historyStore.getPatterns();
        if (CollectionUtil.isNotEmpty(list)) {
            return list.reversed();
        }
        return list;
    }
}
