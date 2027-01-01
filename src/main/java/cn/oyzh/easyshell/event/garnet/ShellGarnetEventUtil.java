package cn.oyzh.easyshell.event.garnet;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.trees.garnet.key.ShellGarnetZSetKeyTreeItem;
import cn.oyzh.event.EventUtil;
import redis.clients.jedis.CommandArguments;

import java.util.List;

/**
 * redis事件工具类，用于发布redis相关事件
 *
 * @author oyzh
 * @since 2027-01-02
 */

public class ShellGarnetEventUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellGarnetEventUtil() {
    }

    // /**
    //  * list行添加事件
    //  *
    //  * @param item   redis树节点
    //  * @param key    键名称
    //  * @param member 成员
    //  */
    // public static void garnetListRowAdded(ShellGarnetListKeyTreeItem item, String key, String member) {
    //     ShellGarnetListRowAddedEvent event = new ShellGarnetListRowAddedEvent();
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
    // public static void garnetSetMemberAdded(ShellGarnetSetKeyTreeItem item, String key, String member) {
    //     ShellGarnetSetMemberAddedEvent event = new ShellGarnetSetMemberAddedEvent();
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
    // public static void garnetZSetMemberAdded(ShellGarnetZSetKeyTreeItem item, String key, String member, Double score) {
    //     ShellGarnetZSetMemberAddedEvent event = new ShellGarnetZSetMemberAddedEvent();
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
    // public static void garnetZSetCoordinateAdded(ShellGarnetZSetKeyTreeItem item, String key, String member, double longitude, double latitude) {
    //     ShellGarnetZSetCoordinateAddedEvent event = new ShellGarnetZSetCoordinateAddedEvent();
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
    // public static void garnetStreamMessageAdded(ShellGarnetStreamKeyTreeItem item, String key, String message) {
    //     ShellGarnetStreamMessageAddedEvent event = new ShellGarnetStreamMessageAddedEvent();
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
    // public static void garnetHashFieldAdded(ShellGarnetHashKeyTreeItem item, String key, String field, String value) {
    //     ShellGarnetHashFieldAddedEvent event = new ShellGarnetHashFieldAddedEvent();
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
    // public static void garnetHyLogElementsAdded(ShellGarnetStringKeyTreeItem item, String key, String[] elements) {
    //     ShellGarnetHyLogElementsAddedEvent event = new ShellGarnetHyLogElementsAddedEvent();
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
    // public static void garnetKeyAdded(ShellConnect connect, String type, String key, int dbIndex) {
    //     ShellGarnetKeyAddedEvent event = new ShellGarnetKeyAddedEvent();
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
    // public static void garnetKeyDeleted(ShellConnect connect, String key, int dbIndex) {
    //     ShellGarnetKeyDeletedEvent event = new ShellGarnetKeyDeletedEvent();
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
    public static void garnetKeyFlushed(ShellConnect connect, Integer dbIndex) {
        ShellGarnetKeyFlushedEvent event = new ShellGarnetKeyFlushedEvent();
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
    public static void garnetKeyTTLUpdated(ShellConnect connect, Long ttl, String key, int dbIndex) {
        ShellGarnetKeyTTLUpdatedEvent event = new ShellGarnetKeyTTLUpdatedEvent();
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
    // public static void garnetKeyRenamed(ShellGarnetKeyTreeItem item, String oldKey) {
    //     ShellGarnetKeyRenamedEvent event = new ShellGarnetKeyRenamedEvent();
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
    // public static void garnetKeyCopied(ShellConnect connect, List<String> key, int dbIndex, int targetDB) {
    //     ShellGarnetKeyCopiedEvent event = new ShellGarnetKeyCopiedEvent();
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
    // public static void garnetKeyMoved(ShellGarnetKeyTreeItem item, int targetDB) {
    //     ShellGarnetKeyMovedEvent event = new ShellGarnetKeyMovedEvent();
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
    public static void garnetKeysCopied(ShellConnect connect, List<String> keys, int dbIndex, int targetDB) {
        ShellGarnetKeysCopiedEvent event = new ShellGarnetKeysCopiedEvent();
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
    public static void garnetKeysMoved(ShellConnect connect, Integer dbIndex, int targetDB) {
        ShellGarnetKeysMovedEvent event = new ShellGarnetKeysMovedEvent();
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
    // public static void garnetPubsubOpen(ShellGarnetPubsubItem item) {
    //     ShellGarnetPubsubOpenEvent event = new ShellGarnetPubsubOpenEvent();
    //     event.data(item);
    //     EventUtil.post(event);
    // }

    /**
     * redis客户端操作
     *
     * @param connectName 连接名称
     * @param arguments   命令参数
     */
    public static void garnetClientAction(String connectName, CommandArguments arguments) {
        ShellGarnetClientActionEvent event = new ShellGarnetClientActionEvent();
        event.data(connectName);
        event.setArguments(arguments);
        EventUtil.postAsync(event);
    }

    /**
     * zset反转视图事件
     *
     * @param item 节点
     */
    public static void garnetZSetReverseView(ShellGarnetZSetKeyTreeItem item) {
        ShellGarnetZSetReverseViewEvent event = new ShellGarnetZSetReverseViewEvent();
        event.data(item);
        EventUtil.post(event);
    }

}
