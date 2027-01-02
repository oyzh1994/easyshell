package cn.oyzh.easyshell.resp;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.resp.ShellRespInfoProp;
import cn.oyzh.easyshell.exception.resp.ShellRespUnsupportedCommandException;
import cn.oyzh.easyshell.resp.key.ShellRespVectorSearchResult;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.query.resp.ShellRespQueryParam;
import cn.oyzh.easyshell.query.resp.ShellRespQueryResult;
import javafx.beans.property.ObjectProperty;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * RESP 兼容协议客户端公共接口。
 * <p>
 * 公共页面、树、查询、导入导出、终端和 LLM 工具只依赖该接口，Jedis 协议共享
 * {@link ShellJedisRespClient}，Valkey 保留自身驱动实现。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public interface ShellRespClient extends ShellBaseClient {

    ShellRespProtocol protocol();
    ShellConnect getShellConnect();
    ShellConnect shellConnect();
    ObjectProperty<ShellConnState> stateProperty();
    void start(int connectTimeout);
    void startDatabase(int dbIndex);
    void startDatabase(int dbIndex, int connectTimeout);
    void close();
    void closeQuiet();
    void reset();
    boolean isConnected();
    boolean isClusterMode();
    boolean isSentinelMode();
    boolean isReadonly();
    void throwClusterException();
    void throwSentinelException();
    void throwReadonlyException();
    void throwCommandException(String command);
    ShellRespCommandSession openCommandSession(Integer dbIndex);
    String getServerVersion();
    String getActualVersion();
    ShellRespInfoProp infoProp();
    void clearInfoProp();
    String info(String section);
    String ping();
    List<Object> role();
    Map<String, String> configGet(String pattern);
    Integer databases();
    int getDB();
    String select(Integer dbIndex);
    String connectName();
    String iid();
    String clientList();
    List<ShellRespSlowlog> slowlogGet();
    List<ShellRespSlowlog> slowlogGet(long entries);
    Map<String, ShellRespCommandInfo> commandInfoView(String... commands);
    Map<String, ShellRespCommandDocument> commandDocsView(String... commands);
    List<String> commandList();
    List<String> commandGetKeys(String... command);
    List<String> pubsubChannels(String pattern);
    long publish(String channel, String message);
    void psubscribe(ShellRespPubSub pubSub, String... patterns);
    String type(Integer dbIndex, String key);
    List<String> typeMulti(Integer dbIndex, Collection<String> keys);
    long dbSize(Integer dbIndex);
    ShellRespScanResult<String> scan(int dbIndex, String cursor, ShellRespScanParams params);
    Set<String> keys(Integer dbIndex, String pattern);
    Set<String> keys(Integer dbIndex, String pattern, ShellRespKeyType type);
    Set<String> allKeys(Integer dbIndex, String pattern);
    Map<Integer, Set<String>> fullKeys(String pattern);
    long move(String key, Integer formDBIndex, int targetDBIndex);
    boolean copy(Integer dbIndex, String srcKey, String dstKey, Integer db, boolean replace);
    String rename(Integer dbIndex, String key, String newKey);
    long del(Integer dbIndex, String... keys);
    long del(Integer dbIndex, Collection<String> keys);
    boolean exists(Integer dbIndex, String key);
    long exists(Integer dbIndex, String... keys);
    long expire(Integer dbIndex, String key, long seconds);
    long persist(Integer dbIndex, String key);
    long ttl(Integer dbIndex, String key);
    long pttl(Integer dbIndex, String key);
    String flushDB(Integer dbIndex);
    Long memoryUsage(Integer dbIndex, String key);
    String objectEncoding(Integer dbIndex, String key);
    Long objectIdletime(Integer dbIndex, String key);
    Long objectRefcount(Integer dbIndex, String key);
    String get(Integer dbIndex, String key);
    byte[] get(Integer dbIndex, byte[] key);
    String set(Integer dbIndex, String key, String value);
    String set(Integer dbIndex, byte[] key, byte[] value);
    boolean setbit(Integer dbIndex, String key, long offset, boolean value);
    String hget(Integer dbIndex, String key, String field);
    Map<String, String> hgetAll(Integer dbIndex, String key);
    long hset(Integer dbIndex, String key, String field, String value);
    long hset(Integer dbIndex, String key, Map<String, String> hash);
    String hmset(Integer dbIndex, String key, Map<String, String> hash);
    long hdel(Integer dbIndex, String key, String... fields);
    boolean hexists(Integer dbIndex, String key, String field);
    String lindex(Integer dbIndex, String key, long index);
    List<String> lrange(Integer dbIndex, String key, long start, long end);
    List<String> lrange(int dbIndex, String key);
    long lpush(Integer dbIndex, String key, String... values);
    long lpushx(Integer dbIndex, String key, String... values);
    long rpush(Integer dbIndex, String key, String... values);
    long rpushx(Integer dbIndex, String key, String... values);
    String lset(Integer dbIndex, String key, int index, String value);
    long lrem(Integer dbIndex, String key, long count, String value);
    long lrem(int dbIndex, String key, String value);
    long sadd(Integer dbIndex, String key, String... members);
    long srem(Integer dbIndex, String key, String... members);
    boolean sismember(Integer dbIndex, String key, String member);
    Set<String> smembers(Integer dbIndex, String key);
    long zadd(Integer dbIndex, String key, double score, String member);
    long zadd(Integer dbIndex, String key, Map<String, Double> scoreMembers);
    List<String> zrange(Integer dbIndex, String key, long start, long end);
    List<String> zrange(int dbIndex, String key);
    Long zrank(Integer dbIndex, String key, String member);
    Double zscore(Integer dbIndex, String key, String member);
    long zrem(Integer dbIndex, String key, String... members);
    List<Double> zmscore(Integer dbIndex, String key, String... members);
    List<Double> zmscore_ext(Integer dbIndex, String key, String... members);
    long pfadd(Integer dbIndex, String key, String... elements);
    long pfcount(Integer dbIndex, String... keys);
    long geoadd(Integer dbIndex, String key, double longitude, double latitude, String member);
    List<ShellRespGeoCoordinate> geopos(Integer dbIndex, String key, String... members);

    /**
     * 是否支持向量集合命令（Redis 8+ / 开启向量预览的 Garnet）
     *
     * @return 结果
     */
    default boolean supportsVectorSet() {
        return false;
    }

    /**
     * 是否支持 VISMEMBER 命令
     *
     * @return 结果
     */
    default boolean supportsVismember() {
        return false;
    }

    /**
     * 添加或更新向量成员
     *
     * @param dbIndex    db索引
     * @param key        键
     * @param vector     向量
     * @param member     成员
     * @param attributes 属性
     * @return 结果
     */
    default boolean vadd(Integer dbIndex, String key, float[] vector, String member, String attributes) {
        throw new ShellRespUnsupportedCommandException(this.getServerVersion(), "8.0.0", "vadd");
    }

    /**
     * 获取向量集合成员数
     *
     * @param dbIndex db索引
     * @param key     键
     * @return 成员数
     */
    default long vcard(Integer dbIndex, String key) {
        throw new ShellRespUnsupportedCommandException(this.getServerVersion(), "8.0.0", "vcard");
    }

    /**
     * 获取向量集合维度
     *
     * @param dbIndex db索引
     * @param key     键
     * @return 维度
     */
    default long vdim(Integer dbIndex, String key) {
        throw new ShellRespUnsupportedCommandException(this.getServerVersion(), "8.0.0", "vdim");
    }

    /**
     * 随机获取向量集合成员
     *
     * @param dbIndex db索引
     * @param key     键
     * @param count   数量
     * @return 成员列表
     */
    default List<String> vrandmember(Integer dbIndex, String key, int count) {
        throw new ShellRespUnsupportedCommandException(this.getServerVersion(), "8.0.0", "vrandmember");
    }

    /**
     * 获取成员向量
     *
     * @param dbIndex db索引
     * @param key     键
     * @param member  成员
     * @return 向量
     */
    default List<Double> vemb(Integer dbIndex, String key, String member) {
        throw new ShellRespUnsupportedCommandException(this.getServerVersion(), "8.0.0", "vemb");
    }

    /**
     * 获取成员属性
     *
     * @param dbIndex db索引
     * @param key     键
     * @param member  成员
     * @return 属性
     */
    default String vgetattr(Integer dbIndex, String key, String member) {
        throw new ShellRespUnsupportedCommandException(this.getServerVersion(), "8.0.0", "vgetattr");
    }

    /**
     * 设置成员属性
     *
     * @param dbIndex    db索引
     * @param key        键
     * @param member     成员
     * @param attributes 属性
     * @return 结果
     */
    default boolean vsetattr(Integer dbIndex, String key, String member, String attributes) {
        throw new ShellRespUnsupportedCommandException(this.getServerVersion(), "8.0.0", "vsetattr");
    }

    /**
     * 删除向量成员
     *
     * @param dbIndex db索引
     * @param key     键
     * @param member  成员
     * @return 结果
     */
    default boolean vrem(Integer dbIndex, String key, String member) {
        throw new ShellRespUnsupportedCommandException(this.getServerVersion(), "8.0.0", "vrem");
    }

    /**
     * 判断成员是否存在
     *
     * @param dbIndex db索引
     * @param key     键
     * @param member  成员
     * @return 结果
     */
    default boolean vismember(Integer dbIndex, String key, String member) {
        throw new ShellRespUnsupportedCommandException(this.getServerVersion(), "8.2.0", "vismember");
    }

    /**
     * 按成员搜索相似向量
     *
     * @param dbIndex db索引
     * @param key     键
     * @param element 成员
     * @param count   返回数量
     * @return 搜索结果
     */
    default List<ShellRespVectorSearchResult> vsimByElement(Integer dbIndex, String key, String element, int count) {
        throw new ShellRespUnsupportedCommandException(this.getServerVersion(), "8.0.0", "vsim");
    }

    /**
     * 按向量搜索相似向量
     *
     * @param dbIndex db索引
     * @param key     键
     * @param vector  向量
     * @param count   返回数量
     * @return 搜索结果
     */
    default List<ShellRespVectorSearchResult> vsimByVector(Integer dbIndex, String key, float[] vector, int count) {
        throw new ShellRespUnsupportedCommandException(this.getServerVersion(), "8.0.0", "vsim");
    }
    ShellRespStreamEntryId xadd(Integer dbIndex, String key, Map<String, String> hash, ShellRespXAddParams params);
    ShellRespStreamEntryId xadd(Integer dbIndex, String key, ShellRespStreamEntryId id, Map<String, String> hash);
    long xdel(Integer dbIndex, String key, ShellRespStreamEntryId... ids);
    List<ShellRespStreamEntry> xrange(Integer dbIndex, String key);
    List<ShellRespStreamEntry> xrange(Integer dbIndex, String key, ShellRespStreamEntryId start);
    List<ShellRespStreamEntry> xrange(Integer dbIndex, String key, ShellRespStreamEntryId start, ShellRespStreamEntryId end, Integer count);
    String jsonGet(Integer dbIndex, String key);
    String jsonSet(Integer dbIndex, String key, String value);
    ShellRespQueryResult query(ShellRespQueryParam param);
}
