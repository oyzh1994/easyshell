package cn.oyzh.easyshell.event.resp;

import redis.clients.jedis.CommandArguments;
import redis.clients.jedis.args.Rawable;
import redis.clients.jedis.util.SafeEncoder;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.trees.resp.key.ShellRespZSetKeyTreeItem;
import cn.oyzh.event.EventUtil;

import java.util.List;

/**
 * redis事件工具类，用于发布redis相关事件
 *
 * @author oyzh
 * @since 2027-01-01
 */

public class ShellRespEventUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellRespEventUtil() {
    }

    // /**
    //  * list行添加事件
    //  *
    //  * @param item   redis树节点
    //  * @param key    键名称
    //  * @param member 成员
    //  */
    // public static void respListRowAdded(ShellRespListKeyTreeItem item, String key, String member) {
    //     ShellRespListRowAddedEvent event = new ShellRespListRowAddedEvent();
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
    // public static void respSetMemberAdded(ShellRespSetKeyTreeItem item, String key, String member) {
    //     ShellRespSetMemberAddedEvent event = new ShellRespSetMemberAddedEvent();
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
    // public static void respZSetMemberAdded(ShellRespZSetKeyTreeItem item, String key, String member, Double score) {
    //     ShellRespZSetMemberAddedEvent event = new ShellRespZSetMemberAddedEvent();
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
    // public static void respZSetCoordinateAdded(ShellRespZSetKeyTreeItem item, String key, String member, double longitude, double latitude) {
    //     ShellRespZSetCoordinateAddedEvent event = new ShellRespZSetCoordinateAddedEvent();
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
    // public static void respStreamMessageAdded(ShellRespStreamKeyTreeItem item, String key, String message) {
    //     ShellRespStreamMessageAddedEvent event = new ShellRespStreamMessageAddedEvent();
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
    // public static void respHashFieldAdded(ShellRespHashKeyTreeItem item, String key, String field, String value) {
    //     ShellRespHashFieldAddedEvent event = new ShellRespHashFieldAddedEvent();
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
    // public static void respHyLogElementsAdded(ShellRespStringKeyTreeItem item, String key, String[] elements) {
    //     ShellRespHyLogElementsAddedEvent event = new ShellRespHyLogElementsAddedEvent();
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
    // public static void respKeyAdded(ShellConnect connect, String type, String key, int dbIndex) {
    //     ShellRespKeyAddedEvent event = new ShellRespKeyAddedEvent();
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
    // public static void respKeyDeleted(ShellConnect connect, String key, int dbIndex) {
    //     ShellRespKeyDeletedEvent event = new ShellRespKeyDeletedEvent();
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
    public static void respKeyFlushed(ShellConnect connect, Integer dbIndex) {
        ShellRespKeyFlushedEvent event = new ShellRespKeyFlushedEvent();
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
    public static void respKeyTTLUpdated(ShellConnect connect, Long ttl, String key, int dbIndex) {
        ShellRespKeyTTLUpdatedEvent event = new ShellRespKeyTTLUpdatedEvent();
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
    // public static void respKeyRenamed(ShellRespKeyTreeItem item, String oldKey) {
    //     ShellRespKeyRenamedEvent event = new ShellRespKeyRenamedEvent();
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
    // public static void respKeyCopied(ShellConnect connect, List<String> key, int dbIndex, int targetDB) {
    //     ShellRespKeyCopiedEvent event = new ShellRespKeyCopiedEvent();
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
    // public static void respKeyMoved(ShellRespKeyTreeItem item, int targetDB) {
    //     ShellRespKeyMovedEvent event = new ShellRespKeyMovedEvent();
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
    public static void respKeysCopied(ShellConnect connect, List<String> keys, int dbIndex, int targetDB) {
        ShellRespKeysCopiedEvent event = new ShellRespKeysCopiedEvent();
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
    public static void respKeysMoved(ShellConnect connect, Integer dbIndex, int targetDB) {
        ShellRespKeysMovedEvent event = new ShellRespKeysMovedEvent();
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
    // public static void respPubsubOpen(ShellRespPubsubItem item) {
    //     ShellRespPubsubOpenEvent event = new ShellRespPubsubOpenEvent();
    //     event.data(item);
    //     EventUtil.post(event);
    // }

    /**
     * 客户端操作（兼容 Jedis 协议埋点）
     *
     * @param connectName 连接名称
     * @param arguments   命令参数
     */
    public static void redisClientAction(String connectName, CommandArguments arguments) {
        List<String> list = new java.util.ArrayList<>();
        if (arguments != null) {
            for (Rawable argument : arguments) {
                list.add(SafeEncoder.encode(argument.getRaw()));
            }
        }
        respClientAction(connectName, list);
    }

    /**
     * RESP 客户端操作
     *
     * @param connectName 连接名称
     * @param arguments   命令参数
     */
    public static void respClientAction(String connectName, List<String> arguments) {
        ShellRespClientActionEvent event = new ShellRespClientActionEvent();
        event.data(connectName);
        event.setArguments(arguments);
        EventUtil.postAsync(event);
    }

    /**
     * zset反转视图事件
     *
     * @param item 节点
     */
    public static void respZSetReverseView(ShellRespZSetKeyTreeItem item) {
        ShellRespZSetReverseViewEvent event = new ShellRespZSetReverseViewEvent();
        event.data(item);
        EventUtil.post(event);
    }

}
