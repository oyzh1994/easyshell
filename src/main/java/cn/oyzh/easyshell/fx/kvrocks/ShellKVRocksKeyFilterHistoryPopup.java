package cn.oyzh.easyshell.fx.kvrocks;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.store.kvrocks.KVRocksKeyFilterHistoryStore;
import cn.oyzh.fx.plus.controls.popup.SearchHistoryPopup;

import java.util.List;

/**
 * redis键过滤历史弹窗
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKVRocksKeyFilterHistoryPopup extends SearchHistoryPopup {

    /**
     * 过滤历史储存
     */
    private final KVRocksKeyFilterHistoryStore historyStore = KVRocksKeyFilterHistoryStore.INSTANCE;

    @Override
    public List<String> getHistories() {
        List<String> list = this.historyStore.getPatterns();
        if (CollectionUtil.isNotEmpty(list)) {
            return list.reversed();
        }
        return list;
    }
}
