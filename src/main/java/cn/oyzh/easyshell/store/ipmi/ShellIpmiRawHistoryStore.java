package cn.oyzh.easyshell.store.ipmi;

import cn.oyzh.easyshell.domain.ipmi.ShellIpmiRawHistory;
import cn.oyzh.store.jdbc.JdbcStandardStore;
import cn.oyzh.store.jdbc.param.OrderByParam;
import cn.oyzh.store.jdbc.param.QueryParam;
import cn.oyzh.store.jdbc.param.SelectParam;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * IPMI 原始命令历史存储：本地 SQLite 持久化，带容量上限并驱逐早期记录。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class ShellIpmiRawHistoryStore extends JdbcStandardStore<ShellIpmiRawHistory> {

    /**
     * 历史数量上限，超过后驱逐最早的记录
     */
    public static final int MAX_SIZE = 50;

    /**
     * 当前实例
     */
    public static final ShellIpmiRawHistoryStore INSTANCE = new ShellIpmiRawHistoryStore();

    /**
     * 历史作用域（未关联连接时使用空串兜底）
     *
     * @param iid 连接id
     * @return 作用域
     */
    private static String scope(String iid) {
        return iid == null ? "" : iid;
    }

    /**
     * 加载指定连接的历史命令（最新在前，最多 {@link #MAX_SIZE} 条）
     *
     * @param iid 连接id
     * @return 命令列表
     */
    public List<String> loadCommands(String iid) {
        SelectParam param = new SelectParam();
        param.addQueryParam(new QueryParam("iid", scope(iid)));
        param.addOrderByParam(new OrderByParam("saveTime", "desc"));
        param.setLimit((long) MAX_SIZE);
        List<ShellIpmiRawHistory> list = super.selectList(param);
        if (list == null || list.isEmpty()) {
            return Collections.emptyList();
        }
        return list.stream().map(ShellIpmiRawHistory::getCommand).collect(Collectors.toList());
    }

    /**
     * 记录一条原始命令：相同命令仅保留最新，超过上限时驱逐最早记录
     *
     * @param iid     连接id
     * @param command 命令文本
     * @return 结果
     */
    public boolean saveCommand(String iid, String command) {
        if (command == null || command.isBlank()) {
            return false;
        }
        String key = scope(iid);
        // 去重：同连接下相同命令只保留一条（最新的）
        this.deleteCommand(key, command);
        long now = System.currentTimeMillis();
        long latest = this.latestSaveTime(key);
        // 保证 saveTime 严格递增，避免同毫秒写入导致淘汰顺序不确定
        long saveTime = Math.max(now, latest + 1);
        ShellIpmiRawHistory model = new ShellIpmiRawHistory();
        model.setIid(key);
        model.setCommand(command);
        model.setSaveTime(saveTime);
        boolean result = this.insert(model);
        if (result) {
            // 超过上限时按保存时间升序驱逐早期记录
            this.evict(key);
        }
        return result;
    }

    /**
     * 获取指定连接最新的保存时间
     *
     * @param iid 连接id
     * @return 保存时间，无记录时返回 0
     */
    private long latestSaveTime(String iid) {
        SelectParam param = new SelectParam();
        param.setLimit(1L);
        param.addQueryColumn("saveTime");
        param.addQueryParam(new QueryParam("iid", iid));
        param.addOrderByParam(new OrderByParam("saveTime", "desc"));
        ShellIpmiRawHistory latest = super.selectOne(param);
        return latest == null ? 0L : latest.getSaveTime();
    }

    /**
     * 驱逐超出上限的早期记录
     *
     * @param iid 连接id
     */
    private void evict(String iid) {
        SelectParam param = new SelectParam();
        param.addQueryColumn("uid");
        param.addQueryParam(new QueryParam("iid", iid));
        param.addOrderByParam(new OrderByParam("saveTime", "asc"));
        List<ShellIpmiRawHistory> list = super.selectList(param);
        if (list == null || list.size() <= MAX_SIZE) {
            return;
        }
        int overflow = list.size() - MAX_SIZE;
        for (int i = 0; i < overflow; i++) {
            ShellIpmiRawHistory expired = list.get(i);
            if (expired != null && expired.getUid() != null) {
                this.delete(expired.getUid());
            }
        }
    }

    /**
     * 删除指定连接下相同命令的历史记录
     *
     * @param iid     连接id
     * @param command 命令文本
     */
    private void deleteCommand(String iid, String command) {
        SelectParam param = new SelectParam();
        param.addQueryColumn("uid");
        param.addQueryParam(new QueryParam("iid", iid));
        param.addQueryParam(new QueryParam("command", command));
        List<ShellIpmiRawHistory> list = super.selectList(param);
        if (list == null || list.isEmpty()) {
            return;
        }
        List<String> ids = new ArrayList<>();
        for (ShellIpmiRawHistory history : list) {
            if (history != null && history.getUid() != null) {
                ids.add(history.getUid());
            }
        }
        for (String id : ids) {
            this.delete(id);
        }
    }

    @Override
    protected Class<ShellIpmiRawHistory> modelClass() {
        return ShellIpmiRawHistory.class;
    }
}
