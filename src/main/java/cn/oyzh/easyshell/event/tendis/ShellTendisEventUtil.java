package cn.oyzh.easyshell.event.tendis;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.trees.tendis.key.ShellTendisZSetKeyTreeItem;
import cn.oyzh.event.EventUtil;
import redis.clients.jedis.CommandArguments;

import java.util.List;

/**
 * redis事件工具类，用于发布redis相关事件
 *
 * @author oyzh
 * @since 2027-01-01
 */

public class ShellTendisEventUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellTendisEventUtil() {
    }

    // /**
    //  * list行添加事件
    //  *
    //  * @param item   redis树节点
    //  * @param key    键名称
    //  * @param member 成员
    //  */
    // public static void tendisListRowAdded(ShellTendisListKeyTreeItem item, String key, String member) {
    //     ShellTendisListRowAddedEvent event = new ShellTendisListRowAddedEvent();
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
    // public static void tendisSetMemberAdded(ShellTendisSetKeyTreeItem item, String key, String member) {
    //     ShellTendisSetMemberAddedEvent event = new ShellTendisSetMemberAddedEvent();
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
    // public static void tendisZSetMemberAdded(ShellTendisZSetKeyTreeItem item, String key, String member, Double score) {
    //     ShellTendisZSetMemberAddedEvent event = new ShellTendisZSetMemberAddedEvent();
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
    // public static void tendisZSetCoordinateAdded(ShellTendisZSetKeyTreeItem item, String key, String member, double longitude, double latitude) {
    //     ShellTendisZSetCoordinateAddedEvent event = new ShellTendisZSetCoordinateAddedEvent();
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
    // public static void tendisStreamMessageAdded(ShellTendisStreamKeyTreeItem item, String key, String message) {
    //     ShellTendisStreamMessageAddedEvent event = new ShellTendisStreamMessageAddedEvent();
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
    // public static void tendisHashFieldAdded(ShellTendisHashKeyTreeItem item, String key, String field, String value) {
    //     ShellTendisHashFieldAddedEvent event = new ShellTendisHashFieldAddedEvent();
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
    // public static void tendisHyLogElementsAdded(ShellTendisStringKeyTreeItem item, String key, String[] elements) {
    //     ShellTendisHyLogElementsAddedEvent event = new ShellTendisHyLogElementsAddedEvent();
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
    // public static void tendisKeyAdded(ShellConnect connect, String type, String key, int dbIndex) {
    //     ShellTendisKeyAddedEvent event = new ShellTendisKeyAddedEvent();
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
    // public static void tendisKeyDeleted(ShellConnect connect, String key, int dbIndex) {
    //     ShellTendisKeyDeletedEvent event = new ShellTendisKeyDeletedEvent();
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
    public static void tendisKeyFlushed(ShellConnect connect, Integer dbIndex) {
        ShellTendisKeyFlushedEvent event = new ShellTendisKeyFlushedEvent();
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
    public static void tendisKeyTTLUpdated(ShellConnect connect, Long ttl, String key, int dbIndex) {
        ShellTendisKeyTTLUpdatedEvent event = new ShellTendisKeyTTLUpdatedEvent();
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
    // public static void tendisKeyRenamed(ShellTendisKeyTreeItem item, String oldKey) {
    //     ShellTendisKeyRenamedEvent event = new ShellTendisKeyRenamedEvent();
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
    // public static void tendisKeyCopied(ShellConnect connect, List<String> key, int dbIndex, int targetDB) {
    //     ShellTendisKeyCopiedEvent event = new ShellTendisKeyCopiedEvent();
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
    // public static void tendisKeyMoved(ShellTendisKeyTreeItem item, int targetDB) {
    //     ShellTendisKeyMovedEvent event = new ShellTendisKeyMovedEvent();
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
    public static void tendisKeysCopied(ShellConnect connect, List<String> keys, int dbIndex, int targetDB) {
        ShellTendisKeysCopiedEvent event = new ShellTendisKeysCopiedEvent();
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
    public static void tendisKeysMoved(ShellConnect connect, Integer dbIndex, int targetDB) {
        ShellTendisKeysMovedEvent event = new ShellTendisKeysMovedEvent();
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
    // public static void tendisPubsubOpen(ShellTendisPubsubItem item) {
    //     ShellTendisPubsubOpenEvent event = new ShellTendisPubsubOpenEvent();
    //     event.data(item);
    //     EventUtil.post(event);
    // }

    /**
     * redis客户端操作
     *
     * @param connectName 连接名称
     * @param arguments   命令参数
     */
    public static void tendisClientAction(String connectName, CommandArguments arguments) {
        ShellTendisClientActionEvent event = new ShellTendisClientActionEvent();
        event.data(connectName);
        event.setArguments(arguments);
        EventUtil.postAsync(event);
    }

    /**
     * zset反转视图事件
     *
     * @param item 节点
     */
    public static void tendisZSetReverseView(ShellTendisZSetKeyTreeItem item) {
        ShellTendisZSetReverseViewEvent event = new ShellTendisZSetReverseViewEvent();
        event.data(item);
        EventUtil.post(event);
    }

}
