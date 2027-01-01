package cn.oyzh.easyshell.kvrocks;

import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.ArrayUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.HexUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.kvrocks.batch.ShellKVRocksCountResult;
import cn.oyzh.easyshell.kvrocks.batch.ShellKVRocksDeleteResult;
import cn.oyzh.easyshell.kvrocks.batch.ShellKVRocksScanResult;
import cn.oyzh.easyshell.kvrocks.batch.ShellKVRocksScanSimpleResult;
import cn.oyzh.easyshell.kvrocks.key.ShellKVRocksHashValue;
import cn.oyzh.easyshell.kvrocks.key.ShellKVRocksJsonValue;
import cn.oyzh.easyshell.kvrocks.key.ShellKVRocksKey;
import cn.oyzh.easyshell.kvrocks.key.ShellKVRocksListValue;
import cn.oyzh.easyshell.kvrocks.key.ShellKVRocksSetValue;
import cn.oyzh.easyshell.kvrocks.key.ShellKVRocksStreamValue;
import cn.oyzh.easyshell.kvrocks.key.ShellKVRocksStringValue;
import cn.oyzh.easyshell.kvrocks.key.ShellKVRocksZSetValue;
import cn.oyzh.i18n.I18nResourceBundle;
import cn.oyzh.i18n.I18nHelper;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import redis.clients.jedis.StreamEntryID;
import redis.clients.jedis.params.ScanParams;
import redis.clients.jedis.resps.ScanResult;
import redis.clients.jedis.resps.StreamEntry;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * redis键工具类
 *
 * @author oyzh
 * @since 2027-01-02
 */

public class ShellKVRocksKeyUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellKVRocksKeyUtil() {
    }

    // /**
    //  * 是否被过滤
    //  *
    //  * @param key     键名称
    //  * @param filters 过滤配置列表
    //  * @return 结果
    //  */
    // public static boolean isFiltered(String key, List<KVRocksFilter> filters) {
    //     if (CollectionUtil.isEmpty(filters) || key == null) {
    //         return false;
    //     }
    //     // 匹配结果
    //     for (KVRocksFilter filter : filters) {
    //         // 未启用，不处理
    //         if (!filter.isEnable()) {
    //             continue;
    //         }
    //         // 模糊匹配
    //         if (filter.isPartMatch() && key.contains(filter.getKw())) {
    //             return true;
    //         }
    //         // 完全匹配
    //         if (key.equalsIgnoreCase(filter.getKw())) {
    //             return true;
    //         }
    //     }
    //     return false;
    // }

    // /**
    //  * 序列化键
    //  *
    //  * @param kvrocksKey redis键
    //  * @return 序列化内容
    //  */
    // public static String serializeNode(ShellKVRocksKey kvrocksKey) {
    //     return serializeNode(kvrocksKey, true);
    // }

    /**
     * 判断字节序列能否安全地作为文本写入导出文件。
     * 条件：合法 UTF-8，且不含 XML 1.0 禁止的控制字符（0x00-0x08/0x0B/0x0C/0x0E-0x1F，
     * 以及代理项区、0xFFFE/0xFFFF）。不满足时改用 0x'hex' 表示，避免导出文件无法解析。
     *
     * @param bytes 字节序列
     * @return 是否可安全作为文本
     */
    private static boolean isTextSafe(byte[] bytes) {
        try {
            CharBuffer chars = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes));
            for (int i = 0; i < chars.length(); i++) {
                char c = chars.charAt(i);
                if (c == 0x9 || c == 0xA || c == 0xD) {
                    // Tab / LF / CR 是 XML 合法字符
                    continue;
                }
                if (c < 0x20 || (c >= 0xD800 && c <= 0xDFFF) || c == 0xFFFE || c == 0xFFFF) {
                    return false;
                }
            }
            return true;
        } catch (CharacterCodingException e) {
            return false;
        }
    }

    /**
     * 序列化键
     *
     * @param kvrocksKey redis键
     * @return 序列化内容
     */
    public static String serializeNode(ShellKVRocksKey kvrocksKey) {
        String result = null;
        // string
        if (kvrocksKey.isStringKey()) {
            ShellKVRocksStringValue stringValue = kvrocksKey.asStringValue();
            Object val = stringValue.getValue();
            // 二进制值统一用 0x'hex' 表示，避免裸控制字符写入 XML/CSV 造成解析失败。
            // 不再依赖 objectEncoding（短二进制是 embstr 而非 raw，原判断会漏掉）。
            if (val instanceof byte[] bytes) {
                return "0x'" + HexUtil.bytesToHex(bytes) + "'";
            }
            if (val instanceof String s) {
                result = s;
            }
        } else if (kvrocksKey.isJsonKey()) {
            ShellKVRocksJsonValue stringValue = kvrocksKey.asJsonValue();
            result = stringValue.getValue();
        } else if (kvrocksKey.isListKey()) { // list
            ShellKVRocksListValue value = kvrocksKey.asListValue();
            List<ShellKVRocksListValue.KVRocksListRow> rows = value.getValue();
            if (CollectionUtil.isEmpty(rows)) {
                return null;
            }
            List<Map<String, Object>> list = new ArrayList<>(rows.size());
            for (ShellKVRocksListValue.KVRocksListRow row : rows) {
                Map<String, Object> map = new HashMap<>();
                map.put("value", row.getValue());
                list.add(map);
            }
            result = JSONUtil.toJson(list);
        } else if (kvrocksKey.isSetKey()) {  // set
            ShellKVRocksSetValue value = kvrocksKey.asSetValue();
            List<ShellKVRocksSetValue.KVRocksSetRow> rows = value.getValue();
            if (CollectionUtil.isEmpty(rows)) {
                return null;
            }
            List<Map<String, Object>> list = new ArrayList<>(rows.size());
            for (ShellKVRocksSetValue.KVRocksSetRow row : rows) {
                Map<String, Object> map = new HashMap<>();
                map.put("value", row.getValue());
                list.add(map);
            }
            result = JSONUtil.toJson(list);
        } else if (kvrocksKey.isZSetKey()) {   // zset
            ShellKVRocksZSetValue value = kvrocksKey.asZSetValue();
            List<ShellKVRocksZSetValue.KVRocksZSetRow> rows = value.getValue();
            if (CollectionUtil.isEmpty(rows)) {
                return null;
            }
            List<Map<String, Object>> list = new ArrayList<>(rows.size());
            for (ShellKVRocksZSetValue.KVRocksZSetRow row : rows) {
                Map<String, Object> map = new HashMap<>();
                map.put("value", row.getValue());
                map.put("score", row.getScore());
                list.add(map);
            }
            result = JSONUtil.toJson(list);
        } else if (kvrocksKey.isStreamKey()) {  // stream
            ShellKVRocksStreamValue value = kvrocksKey.asStreamValue();
            List<ShellKVRocksStreamValue.KVRocksStreamRow> rows = value.getValue();
            if (CollectionUtil.isEmpty(rows)) {
                return null;
            }
            List<Map<String, Object>> list = new ArrayList<>(rows.size());
            for (ShellKVRocksStreamValue.KVRocksStreamRow row : rows) {
                Map<String, Object> map = new HashMap<>();
                map.put("id", row.getId());
                map.put("value", row.getValue());
                list.add(map);
            }
            result = JSONUtil.toJson(list);
        } else if (kvrocksKey.isHashKey()) {   // hash
            ShellKVRocksHashValue value = kvrocksKey.asHashValue();
            List<ShellKVRocksHashValue.KVRocksHashRow> rows = value.getValue();
            if (CollectionUtil.isEmpty(rows)) {
                return null;
            }
            List<Map<String, Object>> list = new ArrayList<>(rows.size());
            for (ShellKVRocksHashValue.KVRocksHashRow row : rows) {
                Map<String, Object> map = new HashMap<>();
                map.put("field", row.getField());
                map.put("value", row.getValue());
                list.add(map);
            }
            result = JSONUtil.toJson(list);
        }
        return result;
    }

    /**
     * 反序列化键
     *
     * @param type  类型
     * @param value 值
     * @return redis键
     */
    public static ShellKVRocksKey deserializeNode(ShellKVRocksKeyType type, String value) {
        // string
        if (type == ShellKVRocksKeyType.STRING) {
            ShellKVRocksKey kvrocksKey = new ShellKVRocksKey();
            kvrocksKey.setType(ShellKVRocksKeyType.STRING);
            if (StringUtil.startWith(value, "0x'")) {
                value = value.substring(3, value.length() - 1);
                byte[] bytes = HexUtil.decodeHexStr(value);
                kvrocksKey.valueOfString(bytes);
            } else {
                kvrocksKey.valueOfString(value == null ? "" : value);
            }
            return kvrocksKey;
        }

        // json
        if (type == ShellKVRocksKeyType.JSON) {
            ShellKVRocksKey kvrocksKey = new ShellKVRocksKey();
            kvrocksKey.setType(ShellKVRocksKeyType.JSON);
            kvrocksKey.valueOfJson(value == null ? "" : value);
            return kvrocksKey;
        }

        // list
        if (type == ShellKVRocksKeyType.LIST) {
            ShellKVRocksKey kvrocksKey = new ShellKVRocksKey();
            kvrocksKey.setType(ShellKVRocksKeyType.LIST);
            List<String> list = new ArrayList<>();
            if (StringUtil.isNotBlank(value)) {
                JSONArray array = JSONUtil.parseArray(value);
                for (int i = 0; i < array.size(); i++) {
                    list.add(array.getJSONObject(i).getString("value"));
                }
            }
            kvrocksKey.valueOfList(list);
            return kvrocksKey;
        }

        // set
        if (type == ShellKVRocksKeyType.SET) {
            ShellKVRocksKey kvrocksKey = new ShellKVRocksKey();
            kvrocksKey.setType(ShellKVRocksKeyType.SET);
            Set<String> list = new HashSet<>();
            if (StringUtil.isNotBlank(value)) {
                JSONArray array = JSONUtil.parseArray(value);
                for (int i = 0; i < array.size(); i++) {
                    list.add(array.getJSONObject(i).getString("value"));
                }
            }
            kvrocksKey.valueOfSet(list);
            return kvrocksKey;
        }

        // zset
        if (type == ShellKVRocksKeyType.ZSET) {
            ShellKVRocksKey kvrocksKey = new ShellKVRocksKey();
            kvrocksKey.setType(ShellKVRocksKeyType.ZSET);
            List<String> list1 = new ArrayList<>();
            List<Double> list2 = new ArrayList<>();
            if (StringUtil.isNotBlank(value)) {
                JSONArray array = JSONUtil.parseArray(value);
                for (int i = 0; i < array.size(); i++) {
                    JSONObject object = array.getJSONObject(i);
                    list1.add(object.getString("value"));
                    list2.add(object.getDouble("score"));
                }
            }
            kvrocksKey.valueOfZSet(list1, list2);
            return kvrocksKey;
        }

        // hash
        if (type == ShellKVRocksKeyType.HASH) {
            ShellKVRocksKey kvrocksKey = new ShellKVRocksKey();
            kvrocksKey.setType(ShellKVRocksKeyType.HASH);
            Map<String, String> map = new HashMap<>();
            if (StringUtil.isNotBlank(value)) {
                JSONArray array = JSONUtil.parseArray(value);
                for (int i = 0; i < array.size(); i++) {
                    JSONObject object = array.getJSONObject(i);
                    map.put(object.getString("field"), object.getString("value"));
                }
            }
            kvrocksKey.valueOfHash(map);
            return kvrocksKey;
        }

        // stream
        if (type == ShellKVRocksKeyType.STREAM) {
            ShellKVRocksKey kvrocksKey = new ShellKVRocksKey();
            kvrocksKey.setType(ShellKVRocksKeyType.STREAM);
            List<StreamEntry> list = new ArrayList<>();
            if (StringUtil.isNotBlank(value)) {
                JSONArray array = JSONUtil.parseArray(value);
                for (int i = 0; i < array.size(); i++) {
                    JSONObject object = array.getJSONObject(i);
                    StreamEntryID id = new StreamEntryID(object.getString("id"));
                    String fields = object.getString("value");
                    Map<String, String> fieldMap;
                    if (StringUtil.isNotBlank(fields)) {
                        // 有内容才解析字段 JSON；空白时用空 Map，避免 xadd 参数不足
                        fieldMap = JSONUtil.toBean(fields, HashMap.class);
                    } else {
                        fieldMap = new HashMap<>();
                    }
                    StreamEntry entry = new StreamEntry(id, fieldMap);
                    list.add(entry);
                }
            }
            kvrocksKey.valueOfStream(list);
            return kvrocksKey;
        }
        return null;
    }

    /**
     * 创建键
     *
     * @param kvrocksKey redis键
     * @param dbIndex  db索引
     * @param client   redis客户端
     */
    public static void createKey(ShellKVRocksKey kvrocksKey, Integer dbIndex, ShellKVRocksClient client) {
        if (kvrocksKey == null || client == null) {
            return;
        }
        String key = kvrocksKey.getKey();
        // string
        if (kvrocksKey.isStringKey()) {
            Object value = kvrocksKey.asStringValue().getValue();
            // 二进制字符串键必须走 byte[] 重载，强转 String 会 ClassCastException
            if (value instanceof byte[] bytes) {
                client.set(dbIndex, key.getBytes(StandardCharsets.UTF_8), bytes);
            } else {
                client.set(dbIndex, key, value == null ? "" : value.toString());
            }
        } else if (kvrocksKey.isJsonKey()) {
            client.jsonSet(dbIndex, key, kvrocksKey.asJsonValue().getValue());
        } else if (kvrocksKey.isListKey()) {// list
            ShellKVRocksListValue value = kvrocksKey.asListValue();
            List<ShellKVRocksListValue.KVRocksListRow> rows = value.getValue();
            String[] arr;
            if (CollectionUtil.isEmpty(rows)) {
                arr = new String[]{""};
            } else {
                List<String> list = rows.parallelStream().map(ShellKVRocksListValue.KVRocksListRow::getValue).collect(Collectors.toList());
                arr = ArrayUtil.toArray(list, String.class);
            }
            // 列表按 LRANGE 顺序序列化，重建必须用 rpush 保持原顺序
            client.rpush(dbIndex, key, arr);
        } else if (kvrocksKey.isSetKey()) {// set
            ShellKVRocksSetValue value = kvrocksKey.asSetValue();
            List<ShellKVRocksSetValue.KVRocksSetRow> rows = value.getValue();
            String[] arr;
            if (CollectionUtil.isEmpty(rows)) {
                arr = new String[]{""};
            } else {
                List<String> list = rows.parallelStream().map(ShellKVRocksSetValue.KVRocksSetRow::getValue).collect(Collectors.toList());
                arr = ArrayUtil.toArray(list, String.class);
            }
            client.sadd(dbIndex, key, arr);
        } else if (kvrocksKey.isZSetKey()) {// zset
            ShellKVRocksZSetValue value = kvrocksKey.asZSetValue();
            List<ShellKVRocksZSetValue.KVRocksZSetRow> rows = value.getValue();
            Map<String, Double> scoreMembers;
            if (CollectionUtil.isEmpty(rows)) {
                scoreMembers = Collections.emptyMap();
            } else {
                scoreMembers = new HashMap<>();
                for (ShellKVRocksZSetValue.KVRocksZSetRow row : rows) {
                    scoreMembers.put(row.getValue(), row.getScore());
                }
            }
            client.zadd(dbIndex, key, scoreMembers);
        } else if (kvrocksKey.isHashKey()) {// hash
            ShellKVRocksHashValue value = kvrocksKey.asHashValue();
            List<ShellKVRocksHashValue.KVRocksHashRow> rows = value.getValue();
            Map<String, String> hash;
            if (CollectionUtil.isEmpty(rows)) {
                hash = Collections.emptyMap();
            } else {
                hash = new HashMap<>();
                for (ShellKVRocksHashValue.KVRocksHashRow row : rows) {
                    hash.put(row.getField(), row.getValue());
                }
            }
            client.hmset(dbIndex, key, hash);
        } else if (kvrocksKey.isStreamKey()) {// stream
            ShellKVRocksStreamValue value = kvrocksKey.asStreamValue();
            List<ShellKVRocksStreamValue.KVRocksStreamRow> rows = value.getValue();
            if (CollectionUtil.isNotEmpty(rows)) {
                for (ShellKVRocksStreamValue.KVRocksStreamRow row : rows) {
                    client.xadd(dbIndex, key, row.getStreamId(), row.getFields());
                }
            }
        }
    }

    /**
     * 获取键值
     *
     * @param kvrocksKey redis键
     * @param dbIndex  db索引
     * @param key      键
     * @param client   redis客户端
     */
    public static void keyValue(ShellKVRocksKey kvrocksKey, Integer dbIndex, String key, ShellKVRocksClient client) {
        // string
        if (kvrocksKey.isStringKey()) {
            // 直接读取原始字节：Jedis.get(String) 用 UTF-8 解码会把非法字节替换成 U+FFFD 造成不可逆损坏。
            // 若字节序列是合法且无 XML 控制字符的 UTF-8 文本，按字符串加载；否则保留字节，
            // serializeNode 会以 0x'hex' 形式输出，导入端可字节级还原。
            byte[] bytes = client.get(dbIndex, key.getBytes(StandardCharsets.UTF_8));
            if (bytes == null) {
                kvrocksKey.valueOfString("");
            } else if (isTextSafe(bytes)) {
                kvrocksKey.valueOfString(new String(bytes, StandardCharsets.UTF_8));
            } else {
                kvrocksKey.valueOfString(bytes);
            }
        } else if (kvrocksKey.isJsonKey()) {
            String value = client.jsonGet(dbIndex, key);
            kvrocksKey.valueOfJson(value);
        } else if (kvrocksKey.isListKey()) {// list
            List<String> value = client.lrange(dbIndex, key);
            kvrocksKey.valueOfList(value);
        } else if (kvrocksKey.isHashKey()) {// hash
            Map<String, String> value = client.hgetAll(dbIndex, key);
            kvrocksKey.valueOfHash(value);
        } else if (kvrocksKey.isSetKey()) {// set
            Set<String> value = client.smembers(dbIndex, key);
            kvrocksKey.valueOfSet(value);
        } else if (kvrocksKey.isZSetKey()) { // zset
            List<String> value = client.zrange(dbIndex, key);
            List<Double> scores = client.zmscore_ext(dbIndex, key, ArrayUtil.toArray(value, String.class));
            kvrocksKey.valueOfZSet(value, scores);
        } else if (kvrocksKey.isStreamKey()) {// stream
            kvrocksKey.valueOfStream(client.xrange(dbIndex, key));
        }
    }

    /**
     * 获取键对象信息
     *
     * @param kvrocksKey redis键
     * @param dbIndex  db索引
     * @param key      键
     * @param client   redis客户端
     */
    public static void keyObject(ShellKVRocksKey kvrocksKey, Integer dbIndex, String key, ShellKVRocksClient client) {
        Long objectRefcount = client.objectRefcount(dbIndex, key);
        Long objectIdletime = client.objectIdletime(dbIndex, key);
        String objectEncoding = client.objectEncoding(dbIndex, key);
        kvrocksKey.setObjectIdletime(objectIdletime);
        kvrocksKey.setObjectRefcount(objectRefcount);
        kvrocksKey.setObjectedEncoding(objectEncoding);
    }

    /**
     * 扫描键
     *
     * @param dbIndex 数据库索引
     * @param cursor  光标
     * @param params  参数
     * @param client  redis客户端
     * @return 扫描结果
     */
    public static ShellKVRocksScanResult scanKeys(Integer dbIndex, String cursor, ScanParams params, ShellKVRocksClient client) {
        // 开始时间
        long start = System.currentTimeMillis();
        // 扫描
        ScanResult<String> result = client.scan(dbIndex, cursor, params);
        ShellKVRocksScanResult scanResult = new ShellKVRocksScanResult();
        if (result == null) {
            return scanResult;
        }
        // 设置游标
        scanResult.setCursor(result.getCursor());
        // 获取游标结果
        List<String> keys = result.getResult();
        // 批量获取键类型
        List<ShellKVRocksKeyType> types = keyType(dbIndex, keys, client);
        if (types == null) {
            throw new RuntimeException(I18nHelper.getKeyTypeFail());
        }
        // 结束时间
        long end = System.currentTimeMillis();
        // 加载耗时
        short loadTime = (short) (end - start);
        // 处理键
        List<ShellKVRocksKey> kvrocksKeys = new ArrayList<>(keys.size());
        for (int i = 0; i < keys.size(); i++) {
            ShellKVRocksKey kvrocksKey = initKey(dbIndex, keys.get(i), types.get(i));
            if (kvrocksKey != null) {
                kvrocksKey.setLoadTime(loadTime);
                kvrocksKeys.add(kvrocksKey);
            }
        }
        scanResult.setKeys(kvrocksKeys);
        return scanResult;
    }

    /**
     * 扫描键，简单模式
     *
     * @param dbIndex 数据库索引
     * @param cursor  光标
     * @param params  参数
     * @param client  redis客户端
     * @return 扫描结果
     */
    public static ShellKVRocksScanSimpleResult scanKeysSimple(Integer dbIndex, String cursor, ScanParams params, ShellKVRocksClient client) {
        // 扫描
        ScanResult<String> result = client.scan(dbIndex, cursor, params);
        ShellKVRocksScanSimpleResult scanResult = new ShellKVRocksScanSimpleResult();
        if (result == null) {
            return scanResult;
        }
        // 设置游标
        scanResult.setCursor(result.getCursor());
        // 获取游标结果
        List<String> keys = result.getResult();
        scanResult.setKeys(keys);
        return scanResult;
    }

    /**
     * 扫描键，简单限制
     *
     * @param dbIndex 数据库索引
     * @param client  redis客户端
     * @param pattern 键模式
     * @param limit   最大限制
     * @return 键列表
     */
    public static List<String> scanKeys(Integer dbIndex, ShellKVRocksClient client, String pattern, int limit) {
        ScanParams params = new ScanParams();
        params.count(limit);
        params.match(pattern);
        ShellKVRocksScanSimpleResult result = scanKeysSimple(dbIndex, null, params, client);
        return result.getKeys();
    }

    /**
     * 统计键
     *
     * @param dbIndex 数据库索引
     * @param cursor  光标
     * @param params  参数
     * @param client  redis客户端
     * @return 本次键数量
     */
    public static ShellKVRocksCountResult countKeys(Integer dbIndex, String cursor, ScanParams params, ShellKVRocksClient client) {
        // 扫描
        ScanResult<String> result = client.scan(dbIndex, cursor, params);
        ShellKVRocksCountResult countResult = new ShellKVRocksCountResult();
        if (result == null) {
            return countResult;
        }
        // 设置游标
        countResult.setCursor(result.getCursor());
        countResult.setCount(CollectionUtil.size(result.getResult()));
        return countResult;
    }

    /**
     * 删除键
     *
     * @param dbIndex 数据库索引
     * @param cursor  光标
     * @param params  参数
     * @param client  redis客户端
     * @return 本次键数量
     */
    public static ShellKVRocksDeleteResult deleteKeys(Integer dbIndex, String cursor, ScanParams params, ShellKVRocksClient client) {
        // 扫描
        ScanResult<String> result = client.scan(dbIndex, cursor, params);
        ShellKVRocksDeleteResult countResult = new ShellKVRocksDeleteResult();
        if (result == null) {
            return countResult;
        }
        // 设置游标
        countResult.setCursor(result.getCursor());
        countResult.setCount(CollectionUtil.size(result.getResult()));
        client.del(dbIndex, result.getResult());
        return countResult;
    }

    /**
     * 获取所有键
     *
     * @param dbIndex db索引
     * @param pattern 键模式
     * @param client  redis客户端
     * @return 键列表
     */
    public static List<ShellKVRocksKey> allKeys(Integer dbIndex, String pattern, ShellKVRocksClient client) {
        // 开始时间
        long start = System.currentTimeMillis();
        // 获取键列表
        Set<String> keys = client.keys(dbIndex, pattern);
        // 批量获取键类型
        List<ShellKVRocksKeyType> types = keyType(dbIndex, keys, client);
        if (types == null) {
            throw new RuntimeException(I18nResourceBundle.i18nString("base.get", "base.keyType", "base.fail"));
        }
        // 结束时间
        long end = System.currentTimeMillis();
        // 加载耗时
        short loadTime = (short) (end - start);
        // 处理键
        List<ShellKVRocksKey> kvrocksKeys = new ArrayList<>(keys.size());
        for (int i = 0; i < keys.size(); i++) {
            ShellKVRocksKey kvrocksKey = initKey(dbIndex, CollectionUtil.get(keys, i), types.get(i));
            kvrocksKey.setLoadTime(loadTime);
            kvrocksKeys.add(kvrocksKey);
        }
        return kvrocksKeys;
    }

    /**
     * 获取键
     *
     * @param dbIndex   db索引
     * @param key       键
     * @param ttl       是否获取ttl
     * @param loadValue 是否加载值
     * @param client    redis客户端
     * @return redis键
     */
    public static ShellKVRocksKey getKey(int dbIndex, String key, boolean ttl, boolean loadValue, ShellKVRocksClient client) {
        return getKey(dbIndex, key, ttl, false, loadValue, client);
    }

    /**
     * 获取键
     *
     * @param dbIndex        db索引
     * @param key            键
     * @param ttl            是否获取ttl
     * @param objectEncoding 是否获取对象编码
     * @param loadValue      是否加载值
     * @param client         redis客户端
     * @return redis键
     */
    public static ShellKVRocksKey getKey(int dbIndex, String key, boolean ttl, boolean objectEncoding, boolean loadValue, ShellKVRocksClient client) {
        // 开始时间
        long start = System.currentTimeMillis();
        // 初始化键
        ShellKVRocksKey kvrocksKey = initKey(dbIndex, key, keyType(dbIndex, key, client));
        if (kvrocksKey == null) {
            return null;
        }
        // ttl
        if (ttl) {
            kvrocksKey.setTtl(client.ttl(dbIndex, key));
        }
        // 对象编码
        if (objectEncoding) {
            kvrocksKey.setObjectedEncoding(client.objectEncoding(dbIndex, key));
        }
        // 值
        if (loadValue) {
            keyValue(kvrocksKey, dbIndex, key, client);
        }
        // 结束时间
        long end = System.currentTimeMillis();
        // 加载耗时
        long loadTime = end - start;
        kvrocksKey.setLoadTime((short) loadTime);
        return kvrocksKey;
    }

    /**
     * 初始化键
     *
     * @param dbIndex db索引
     * @param key     键名称
     * @param type    键类型
     * @return redis键
     */
    public static ShellKVRocksKey initKey(int dbIndex, String key, ShellKVRocksKeyType type) {
        // 创建键
        ShellKVRocksKey kvrocksKey = null;
        switch (type) {
            case ShellKVRocksKeyType.STRING,
                 ShellKVRocksKeyType.JSON,
                 ShellKVRocksKeyType.LIST,
                 ShellKVRocksKeyType.SET,
                 ShellKVRocksKeyType.ZSET,
                 ShellKVRocksKeyType.HASH,
                 ShellKVRocksKeyType.STREAM -> kvrocksKey = new ShellKVRocksKey();
            case null, default -> JulLog.warn("type:{} is not support!", type);
        }
        // 处理键
        if (kvrocksKey != null) {
            kvrocksKey.type(type);
            kvrocksKey.setKey(key);
            kvrocksKey.setDbIndex(dbIndex);
        }
        return kvrocksKey;
    }

    /**
     * 获取键类型
     *
     * @param dbIndex 数据库索引
     * @param key     键
     * @param client  redis客户端
     * @return 结果
     */
    public static ShellKVRocksKeyType keyType(Integer dbIndex, String key, ShellKVRocksClient client) {
        try {
            String type = client.type(dbIndex, key);
            return ShellKVRocksKeyType.valueOfType(type);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return null;
    }

    /**
     * 获取键统计值
     *
     * @param dbIndex 数据库索引
     * @param key     键
     * @param client  redis客户端
     * @return 统计值
     */
    public static Long count(Integer dbIndex, String key, ShellKVRocksClient client) {
        try {
            return client.pfcount(dbIndex, key);
        } catch (Exception ex) {
            if (!StringUtil.containsAny(ex.getMessage(), "WRONGTYPE Key is not a valid HyperLogLog string value")) {
                JulLog.error("Exception caught", ex);
            }
        }
        return null;
    }

    /**
     * 是否统计值
     *
     * @param dbIndex 数据库索引
     * @param key     键
     * @param client  redis客户端
     * @return 结果
     */
    public static boolean isHylog(Integer dbIndex, String key, ShellKVRocksClient client) {
        try {
            client.pfcount(dbIndex, key);
            return true;
        } catch (Exception ex) {
            if (!StringUtil.containsAny(ex.getMessage(), "WRONGTYPE Key is not a valid HyperLogLog string value")) {
                JulLog.error("Exception caught", ex);
            }
        }
        return false;
    }

    /**
     * 获取键类型
     *
     * @param dbIndex 数据库索引
     * @param keys    键
     * @param client  redis客户端
     * @return 结果
     */
    public static List<ShellKVRocksKeyType> keyType(Integer dbIndex, Collection<String> keys, ShellKVRocksClient client) {
        try {
            List<String> types = client.typeMulti(dbIndex, keys);
            if (types.size() == keys.size()) {
                List<ShellKVRocksKeyType> list = new ArrayList<>();
                for (String type : types) {
                    list.add(ShellKVRocksKeyType.valueOfType(type));
                }
                return list;
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return null;
    }

    /**
     * 获取键列表
     *
     * @param client       客户端
     * @param dbIndex      db索引
     * @param pattern      模式
     * @param existingKeys 已存在的键列表
     * @param limit        限制数量
     * @return 键列表
     */
    public static List<ShellKVRocksKey> getKeys(ShellKVRocksClient client, int dbIndex, String pattern, List<String> existingKeys, int limit) {
        // 当前光标
        String cursor = null;
        // 扫描参数
        ScanParams params = new ScanParams();
        params.match(pattern);
        // 全部节点
        List<ShellKVRocksKey> allKeys = new ArrayList<>();
        // 数据计数
        int count = 0;
        // 扫描数据
        while (true) {
            // 设置加载数量
            if (limit > 0) {
                params.count(Math.min(limit - count, 1000));
            } else {
                params.count(1000);
            }
            // 扫描数据
            ShellKVRocksScanResult result = ShellKVRocksKeyUtil.scanKeys(dbIndex, cursor, params, client);
            // 添加到集合
            List<ShellKVRocksKey> keys = result.getKeys();
            if (CollectionUtil.isNotEmpty(keys)) {
                if (existingKeys.isEmpty()) {
                    allKeys.addAll(keys);
                    count += keys.size();
                } else {
                    for (ShellKVRocksKey key : keys) {
                        if (!existingKeys.contains(key.getKey())) {
                            allKeys.add(key);
                            count++;
                        }
                    }
                }
            }
            // 查询结束
            if (result.isFinish() || (limit > 0 && count >= limit)) {
                break;
            }
            // 更新光标
            cursor = result.getCursor();
        }
        if (limit > 0 && allKeys.size() > limit) {
            return allKeys.subList(0, limit);
        }
        return allKeys;
    }
}
