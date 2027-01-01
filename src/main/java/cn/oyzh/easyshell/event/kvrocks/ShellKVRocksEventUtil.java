package cn.oyzh.easyshell.event.kvrocks;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.trees.kvrocks.key.ShellKVRocksZSetKeyTreeItem;
import cn.oyzh.event.EventUtil;
import redis.clients.jedis.CommandArguments;

import java.util.List;

/**
 * redis事件工具类，用于发布redis相关事件
 *
 * @author oyzh
 * @since 2027-01-02
 */

public class ShellKVRocksEventUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellKVRocksEventUtil() {
    }

    // /**
    //  * list行添加事件
    //  *
    //  * @param item   redis树节点
    //  * @param key    键名称
    //  * @param member 成员
    //  */
    // public static void kvrocksListRowAdded(ShellKVRocksListKeyTreeItem item, String key, String member) {
    //     ShellKVRocksListRowAddedEvent event = new ShellKVRocksListRowAddedEvent();
    //     event.data(item);
    //     event.setKey(key);
    //     event.setMember(member);
    //     EventUtil.post(event);
    // }
    //
    // /**
    //  * set成员添加事件
    //  *
    //  * @param item   redis树节点
    //  * @param key    键名称
    //  * @param member 成员
    //  */
    // public static void kvrocksSetMemberAdded(ShellKVRocksSetKeyTreeItem item, String key, String member) {
    //     ShellKVRocksSetMemberAddedEvent event = new ShellKVRocksSetMemberAddedEvent();
    //     event.data(item);
    //     event.setKey(key);
    //     event.setMember(member);
    //     EventUtil.post(event);
    // }
    //
    // /**
    //  * zset成员添加事件
    //  *
    //  * @param item   redis树节点
    //  * @param key    键名称
    //  * @param member 成员
    //  * @param score  成员
    //  */
    // public static void kvrocksZSetMemberAdded(ShellKVRocksZSetKeyTreeItem item, String key, String member, Double score) {
    //     ShellKVRocksZSetMemberAddedEvent event = new ShellKVRocksZSetMemberAddedEvent();
    //     event.data(item);
    //     event.setKey(key);
    //     event.setScore(score);
    //     event.setMember(member);
    //     EventUtil.post(event);
    // }
    //
    // /**
    //  * zset地理坐标添加事件
    //  *
    //  * @param item      redis树节点
    //  * @param key       键名称
    //  * @param member    成员
    //  * @param longitude 经度
    //  * @param latitude  纬度
    //  */
    // public static void kvrocksZSetCoordinateAdded(ShellKVRocksZSetKeyTreeItem item, String key, String member, double longitude, double latitude) {
    //     ShellKVRocksZSetCoordinateAddedEvent event = new ShellKVRocksZSetCoordinateAddedEvent();
    //     event.data(item);
    //     event.setKey(key);
    //     event.setMember(member);
    //     event.setLatitude(latitude);
    //     event.setLongitude(longitude);
    //     EventUtil.post(event);
    // }
    //
    // /**
    //  * stream消息添加事件
    //  *
    //  * @param item    redis树节点
    //  * @param key     键名称
    //  * @param message 内容
    //  */
    // public static void kvrocksStreamMessageAdded(ShellKVRocksStreamKeyTreeItem item, String key, String message) {
    //     ShellKVRocksStreamMessageAddedEvent event = new ShellKVRocksStreamMessageAddedEvent();
    //     event.data(item);
    //     event.setKey(key);
    //     event.setMessage(message);
    //     EventUtil.post(event);
    // }
    //
    // /**
    //  * hash字段添加事件
    //  *
    //  * @param item  redis树节点
    //  * @param key   键名称
    //  * @param field 字段名称
    //  * @param value 字段值
    //  */
    // public static void kvrocksHashFieldAdded(ShellKVRocksHashKeyTreeItem item, String key, String field, String value) {
    //     ShellKVRocksHashFieldAddedEvent event = new ShellKVRocksHashFieldAddedEvent();
    //     event.data(item);
    //     event.setKey(key);
    //     event.setField(field);
    //     event.setValue(value);
    //     EventUtil.post(event);
    // }
    //
    // /**
    //  * hylog元素添加事件
    //  *
    //  * @param item     redis树节点
    //  * @param key      键名称
    //  * @param elements 统计元素
    //  */
    // public static void kvrocksHyLogElementsAdded(ShellKVRocksStringKeyTreeItem item, String key, String[] elements) {
    //     ShellKVRocksHyLogElementsAddedEvent event = new ShellKVRocksHyLogElementsAddedEvent();
    //     event.data(item);
    //     event.setKey(key);
    //     event.setElements(elements);
    //     EventUtil.post(event);
    // }

    // /**
    //  * 键添加事件
    //  *
    //  * @param connect redis连接
    //  * @param type    键类型
    //  * @param key     键名称
    //  */
    // public static void kvrocksKeyAdded(ShellConnect connect, String type, String key, int dbIndex) {
    //     ShellKVRocksKeyAddedEvent event = new ShellKVRocksKeyAddedEvent();
    //     event.data(connect);
    //     event.setKey(key);
    //     event.setType(type);
    //     event.setDbIndex(dbIndex);
    //     EventUtil.post(event);
    // }

    // /**
    //  * 键删除事件
    //  *
    //  * @param connect redis连接
    //  * @param key     键名称
    //  * @param dbIndex 库
    //  */
    // public static void kvrocksKeyDeleted(ShellConnect connect, String key, int dbIndex) {
    //     ShellKVRocksKeyDeletedEvent event = new ShellKVRocksKeyDeletedEvent();
    //     event.data(connect);
    //     event.setKey(key);
    //     event.setDbIndex(dbIndex);
    //     EventUtil.post(event);
    // }

    /**
     * 键刷新事件
     *
     * @param connect 连接
     * @param dbIndex 数据库
     */
    public static void kvrocksKeyFlushed(ShellConnect connect, Integer dbIndex) {
        ShellKVRocksKeyFlushedEvent event = new ShellKVRocksKeyFlushedEvent();
        event.data(dbIndex);
        event.setConnect(connect);
        EventUtil.post(event);
    }

    /**
     * 键ttl更新事件
     *
     * @param connect 连接
     * @param ttl     ttl值
     * @param key     键名称
     * @param dbIndex 数据库索引
     */
    public static void kvrocksKeyTTLUpdated(ShellConnect connect, Long ttl, String key, int dbIndex) {
        ShellKVRocksKeyTTLUpdatedEvent event = new ShellKVRocksKeyTTLUpdatedEvent();
        event.data(connect);
        event.setTtl(ttl);
        event.setKey(key);
        event.setDbIndex(dbIndex);
        EventUtil.post(event);
    }

    // /**
    //  * 键更名事件
    //  *
    //  * @param item   redis树节点
    //  * @param oldKey 旧名称
    //  */
    // public static void kvrocksKeyRenamed(ShellKVRocksKeyTreeItem item, String oldKey) {
    //     ShellKVRocksKeyRenamedEvent event = new ShellKVRocksKeyRenamedEvent();
    //     event.data(item);
    //     event.setOldKey(oldKey);
    //     EventUtil.post(event);
    // }

    // /**
    //  * 键复制事件
    //  *
    //  * @param connect  redis树节点
    //  * @param targetDB 目标库
    //  */
    // public static void kvrocksKeyCopied(ShellConnect connect, List<String> key, int dbIndex, int targetDB) {
    //     ShellKVRocksKeyCopiedEvent event = new ShellKVRocksKeyCopiedEvent();
    //     event.data(key);
    //     event.setDbIndex(dbIndex);
    //     event.setConnect(connect);
    //     event.setTargetDB(targetDB);
    //     EventUtil.post(event);
    // }
    //
    // /**
    //  * 键移动事件
    //  *
    //  * @param item     redis树节点
    //  * @param targetDB 目标库
    //  */
    // public static void kvrocksKeyMoved(ShellKVRocksKeyTreeItem item, int targetDB) {
    //     ShellKVRocksKeyMovedEvent event = new ShellKVRocksKeyMovedEvent();
    //     event.data(item);
    //     event.setTargetDB(targetDB);
    //     EventUtil.post(event);
    // }

    /**
     * 多个键复制事件
     *
     * @param connect  redis树节点
     * @param keys     键列表
     * @param dbIndex  库
     * @param targetDB 目标库
     */
    public static void kvrocksKeysCopied(ShellConnect connect, List<String> keys, int dbIndex, int targetDB) {
        ShellKVRocksKeysCopiedEvent event = new ShellKVRocksKeysCopiedEvent();
        event.data(keys);
        event.setSourceDB(dbIndex);
        event.setConnect(connect);
        event.setTargetDB(targetDB);
        EventUtil.post(event);
    }

    /**
     * 多个键移动事件
     *
     * @param connect  连接
     * @param dbIndex  数据库
     * @param targetDB 目标库
     */
    public static void kvrocksKeysMoved(ShellConnect connect, Integer dbIndex, int targetDB) {
        ShellKVRocksKeysMovedEvent event = new ShellKVRocksKeysMovedEvent();
        event.data(dbIndex);
        event.setConnect(connect);
        event.setTargetDB(targetDB);
        EventUtil.post(event);
    }

    // /**
    //  * 订阅打开事件
    //  *
    //  * @param item redis节点
    //  */
    // public static void kvrocksPubsubOpen(ShellKVRocksPubsubItem item) {
    //     ShellKVRocksPubsubOpenEvent event = new ShellKVRocksPubsubOpenEvent();
    //     event.data(item);
    //     EventUtil.post(event);
    // }

    /**
     * redis客户端操作
     *
     * @param connectName 连接名称
     * @param arguments   命令参数
     */
    public static void kvrocksClientAction(String connectName, CommandArguments arguments) {
        ShellKVRocksClientActionEvent event = new ShellKVRocksClientActionEvent();
        event.data(connectName);
        event.setArguments(arguments);
        EventUtil.postAsync(event);
    }

    /**
     * zset反转视图事件
     *
     * @param item 节点
     */
    public static void kvrocksZSetReverseView(ShellKVRocksZSetKeyTreeItem item) {
        ShellKVRocksZSetReverseViewEvent event = new ShellKVRocksZSetReverseViewEvent();
        event.data(item);
        EventUtil.post(event);
    }

}
