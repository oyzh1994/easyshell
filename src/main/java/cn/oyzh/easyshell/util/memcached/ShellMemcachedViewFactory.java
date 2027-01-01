package cn.oyzh.easyshell.util.memcached;

import cn.oyzh.easyshell.controller.memcached.node.ShellMemcachedAddKeyController;
import cn.oyzh.easyshell.controller.memcached.node.ShellMemcachedKeyTTLController;
import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;

/**
 * memcached页面工厂
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedViewFactory {

    /**
     * 新增memcached键
     *
     * @param client memcached客户端
     * @return StageAdapter
     */
    public static StageAdapter addKey(ShellMemcachedClient client) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellMemcachedAddKeyController.class, StageManager.getPrimaryStage());
            adapter.setProp("client", client);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 修改memcached键TTL
     *
     * @param client memcached客户端
     * @param key    键
     * @param ttl    当前TTL（秒，-1表示永不过期，null表示未知）
     * @return StageAdapter
     */
    public static StageAdapter ttlKey(ShellMemcachedClient client, String key, Long ttl) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellMemcachedKeyTTLController.class, StageManager.getPrimaryStage());
            adapter.setProp("client", client);
            adapter.setProp("key", key);
            adapter.setProp("ttl", ttl);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }
}
