package cn.oyzh.easyshell.dragonfly;

import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.ArrayUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.HexUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dragonfly.batch.ShellDragonflyCountResult;
import cn.oyzh.easyshell.dragonfly.batch.ShellDragonflyDeleteResult;
import cn.oyzh.easyshell.dragonfly.batch.ShellDragonflyScanResult;
import cn.oyzh.easyshell.dragonfly.batch.ShellDragonflyScanSimpleResult;
import cn.oyzh.easyshell.dragonfly.key.ShellDragonflyHashValue;
import cn.oyzh.easyshell.dragonfly.key.ShellDragonflyJsonValue;
import cn.oyzh.easyshell.dragonfly.key.ShellDragonflyKey;
import cn.oyzh.easyshell.dragonfly.key.ShellDragonflyListValue;
import cn.oyzh.easyshell.dragonfly.key.ShellDragonflySetValue;
import cn.oyzh.easyshell.dragonfly.key.ShellDragonflyStreamValue;
import cn.oyzh.easyshell.dragonfly.key.ShellDragonflyStringValue;
import cn.oyzh.easyshell.dragonfly.key.ShellDragonflyZSetValue;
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
 * dragonfly键工具类
 *
 * @author oyzh
 * @since 2027-01-01
 */

public class ShellDragonflyKeyUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellDragonflyKeyUtil() {
    }

    // /**
    //  * 是否被过滤
    //  *
    //  * @param key     键名称
    //  * @param filters 过滤配置列表
    //  * @return 结果
    //  */
    // public static boolean isFiltered(String key, List<DragonflyFilter> filters) {
    //     if (CollectionUtil.isEmpty(filters) || key == null) {
    //         return false;
    //     }
    //     // 匹配结果
    //     for (DragonflyFilter filter : filters) {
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
    //  * @param dragonflyKey dragonfly键
    //  * @return 序列化内容
    //  */
    // public static String serializeNode(ShellDragonflyKey dragonflyKey) {
    //     return serializeNode(dragonflyKey, true);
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
     * @param dragonflyKey dragonfly键
     * @return 序列化内容
     */
    public static String serializeNode(ShellDragonflyKey dragonflyKey) {
        String result = null;
        // string
        if (dragonflyKey.isStringKey()) {
            ShellDragonflyStringValue stringValue = dragonflyKey.asStringValue();
            Object val = stringValue.getValue();
            // 二进制值统一用 0x'hex' 表示，避免裸控制字符写入 XML/CSV 造成解析失败。
            // 不再依赖 objectEncoding（短二进制是 embstr 而非 raw，原判断会漏掉）。
            if (val instanceof byte[] bytes) {
                return "0x'" + HexUtil.bytesToHex(bytes) + "'";
            }
            if (val instanceof String s) {
                result = s;
            }
        } else if (dragonflyKey.isJsonKey()) {
            ShellDragonflyJsonValue stringValue = dragonflyKey.asJsonValue();
            result = stringValue.getValue();
        } else if (dragonflyKey.isListKey()) { // list
            ShellDragonflyListValue value = dragonflyKey.asListValue();
            List<ShellDragonflyListValue.DragonflyListRow> rows = value.getValue();
            if (CollectionUtil.isEmpty(rows)) {
                return null;
            }
            List<Map<String, Object>> list = new ArrayList<>(rows.size());
            for (ShellDragonflyListValue.DragonflyListRow row : rows) {
                Map<String, Object> map = new HashMap<>();
                map.put("value", row.getValue());
                list.add(map);
            }
            result = JSONUtil.toJson(list);
        } else if (dragonflyKey.isSetKey()) {  // set
            ShellDragonflySetValue value = dragonflyKey.asSetValue();
            List<ShellDragonflySetValue.DragonflySetRow> rows = value.getValue();
            if (CollectionUtil.isEmpty(rows)) {
                return null;
            }
            List<Map<String, Object>> list = new ArrayList<>(rows.size());
            for (ShellDragonflySetValue.DragonflySetRow row : rows) {
                Map<String, Object> map = new HashMap<>();
                map.put("value", row.getValue());
                list.add(map);
            }
            result = JSONUtil.toJson(list);
        } else if (dragonflyKey.isZSetKey()) {   // zset
            ShellDragonflyZSetValue value = dragonflyKey.asZSetValue();
            List<ShellDragonflyZSetValue.DragonflyZSetRow> rows = value.getValue();
            if (CollectionUtil.isEmpty(rows)) {
                return null;
            }
            List<Map<String, Object>> list = new ArrayList<>(rows.size());
            for (ShellDragonflyZSetValue.DragonflyZSetRow row : rows) {
                Map<String, Object> map = new HashMap<>();
                map.put("value", row.getValue());
                map.put("score", row.getScore());
                list.add(map);
            }
            result = JSONUtil.toJson(list);
        } else if (dragonflyKey.isStreamKey()) {  // stream
            ShellDragonflyStreamValue value = dragonflyKey.asStreamValue();
            List<ShellDragonflyStreamValue.DragonflyStreamRow> rows = value.getValue();
            if (CollectionUtil.isEmpty(rows)) {
                return null;
            }
            List<Map<String, Object>> list = new ArrayList<>(rows.size());
            for (ShellDragonflyStreamValue.DragonflyStreamRow row : rows) {
                Map<String, Object> map = new HashMap<>();
                map.put("id", row.getId());
                map.put("value", row.getValue());
                list.add(map);
            }
            result = JSONUtil.toJson(list);
        } else if (dragonflyKey.isHashKey()) {   // hash
            ShellDragonflyHashValue value = dragonflyKey.asHashValue();
            List<ShellDragonflyHashValue.DragonflyHashRow> rows = value.getValue();
            if (CollectionUtil.isEmpty(rows)) {
                return null;
            }
            List<Map<String, Object>> list = new ArrayList<>(rows.size());
            for (ShellDragonflyHashValue.DragonflyHashRow row : rows) {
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
     * @return dragonfly键
     */
    public static ShellDragonflyKey deserializeNode(ShellDragonflyKeyType type, String value) {
        // string
        if (type == ShellDragonflyKeyType.STRING) {
            ShellDragonflyKey dragonflyKey = new ShellDragonflyKey();
            dragonflyKey.setType(ShellDragonflyKeyType.STRING);
            if (StringUtil.startWith(value, "0x'")) {
                value = value.substring(3, value.length() - 1);
                byte[] bytes = HexUtil.decodeHexStr(value);
                dragonflyKey.valueOfString(bytes);
            } else {
                dragonflyKey.valueOfString(value == null ? "" : value);
            }
            return dragonflyKey;
        }

        // json
        if (type == ShellDragonflyKeyType.JSON) {
            ShellDragonflyKey dragonflyKey = new ShellDragonflyKey();
            dragonflyKey.setType(ShellDragonflyKeyType.JSON);
            dragonflyKey.valueOfJson(value == null ? "" : value);
            return dragonflyKey;
        }

        // list
        if (type == ShellDragonflyKeyType.LIST) {
            ShellDragonflyKey dragonflyKey = new ShellDragonflyKey();
            dragonflyKey.setType(ShellDragonflyKeyType.LIST);
            List<String> list = new ArrayList<>();
            if (StringUtil.isNotBlank(value)) {
                JSONArray array = JSONUtil.parseArray(value);
                for (int i = 0; i < array.size(); i++) {
                    list.add(array.getJSONObject(i).getString("value"));
                }
            }
            dragonflyKey.valueOfList(list);
            return dragonflyKey;
        }

        // set
        if (type == ShellDragonflyKeyType.SET) {
            ShellDragonflyKey dragonflyKey = new ShellDragonflyKey();
            dragonflyKey.setType(ShellDragonflyKeyType.SET);
            Set<String> list = new HashSet<>();
            if (StringUtil.isNotBlank(value)) {
                JSONArray array = JSONUtil.parseArray(value);
                for (int i = 0; i < array.size(); i++) {
                    list.add(array.getJSONObject(i).getString("value"));
                }
            }
            dragonflyKey.valueOfSet(list);
            return dragonflyKey;
        }

        // zset
        if (type == ShellDragonflyKeyType.ZSET) {
            ShellDragonflyKey dragonflyKey = new ShellDragonflyKey();
            dragonflyKey.setType(ShellDragonflyKeyType.ZSET);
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
            dragonflyKey.valueOfZSet(list1, list2);
            return dragonflyKey;
        }

        // hash
        if (type == ShellDragonflyKeyType.HASH) {
            ShellDragonflyKey dragonflyKey = new ShellDragonflyKey();
            dragonflyKey.setType(ShellDragonflyKeyType.HASH);
            Map<String, String> map = new HashMap<>();
            if (StringUtil.isNotBlank(value)) {
                JSONArray array = JSONUtil.parseArray(value);
                for (int i = 0; i < array.size(); i++) {
                    JSONObject object = array.getJSONObject(i);
                    map.put(object.getString("field"), object.getString("value"));
                }
            }
            dragonflyKey.valueOfHash(map);
            return dragonflyKey;
        }

        // stream
        if (type == ShellDragonflyKeyType.STREAM) {
            ShellDragonflyKey dragonflyKey = new ShellDragonflyKey();
            dragonflyKey.setType(ShellDragonflyKeyType.STREAM);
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
            dragonflyKey.valueOfStream(list);
            return dragonflyKey;
        }
        return null;
    }

    /**
     * 创建键
     *
     * @param dragonflyKey dragonfly键
     * @param dbIndex  db索引
     * @param client   dragonfly客户端
     */
    public static void createKey(ShellDragonflyKey dragonflyKey, Integer dbIndex, ShellDragonflyClient client) {
        if (dragonflyKey == null || client == null) {
            return;
        }
        String key = dragonflyKey.getKey();
        // string
        if (dragonflyKey.isStringKey()) {
            Object value = dragonflyKey.asStringValue().getValue();
            // 二进制字符串键必须走 byte[] 重载，强转 String 会 ClassCastException
            if (value instanceof byte[] bytes) {
                client.set(dbIndex, key.getBytes(StandardCharsets.UTF_8), bytes);
            } else {
                client.set(dbIndex, key, value == null ? "" : value.toString());
            }
        } else if (dragonflyKey.isJsonKey()) {
            client.jsonSet(dbIndex, key, dragonflyKey.asJsonValue().getValue());
        } else if (dragonflyKey.isListKey()) {// list
            ShellDragonflyListValue value = dragonflyKey.asListValue();
            List<ShellDragonflyListValue.DragonflyListRow> rows = value.getValue();
            String[] arr;
            if (CollectionUtil.isEmpty(rows)) {
                arr = new String[]{""};
            } else {
                List<String> list = rows.parallelStream().map(ShellDragonflyListValue.DragonflyListRow::getValue).collect(Collectors.toList());
                arr = ArrayUtil.toArray(list, String.class);
            }
            // 列表按 LRANGE 顺序序列化，重建必须用 rpush 保持原顺序
            client.rpush(dbIndex, key, arr);
        } else if (dragonflyKey.isSetKey()) {// set
            ShellDragonflySetValue value = dragonflyKey.asSetValue();
            List<ShellDragonflySetValue.DragonflySetRow> rows = value.getValue();
            String[] arr;
            if (CollectionUtil.isEmpty(rows)) {
                arr = new String[]{""};
            } else {
                List<String> list = rows.parallelStream().map(ShellDragonflySetValue.DragonflySetRow::getValue).collect(Collectors.toList());
                arr = ArrayUtil.toArray(list, String.class);
            }
            client.sadd(dbIndex, key, arr);
        } else if (dragonflyKey.isZSetKey()) {// zset
            ShellDragonflyZSetValue value = dragonflyKey.asZSetValue();
            List<ShellDragonflyZSetValue.DragonflyZSetRow> rows = value.getValue();
            Map<String, Double> scoreMembers;
            if (CollectionUtil.isEmpty(rows)) {
                scoreMembers = Collections.emptyMap();
            } else {
                scoreMembers = new HashMap<>();
                for (ShellDragonflyZSetValue.DragonflyZSetRow row : rows) {
                    scoreMembers.put(row.getValue(), row.getScore());
                }
            }
            client.zadd(dbIndex, key, scoreMembers);
        } else if (dragonflyKey.isHashKey()) {// hash
            ShellDragonflyHashValue value = dragonflyKey.asHashValue();
            List<ShellDragonflyHashValue.DragonflyHashRow> rows = value.getValue();
            Map<String, String> hash;
            if (CollectionUtil.isEmpty(rows)) {
                hash = Collections.emptyMap();
            } else {
                hash = new HashMap<>();
                for (ShellDragonflyHashValue.DragonflyHashRow row : rows) {
                    hash.put(row.getField(), row.getValue());
                }
            }
            client.hmset(dbIndex, key, hash);
        } else if (dragonflyKey.isStreamKey()) {// stream
            ShellDragonflyStreamValue value = dragonflyKey.asStreamValue();
            List<ShellDragonflyStreamValue.DragonflyStreamRow> rows = value.getValue();
            if (CollectionUtil.isNotEmpty(rows)) {
                for (ShellDragonflyStreamValue.DragonflyStreamRow row : rows) {
                    client.xadd(dbIndex, key, row.getStreamId(), row.getFields());
                }
            }
        }
    }

    /**
     * 获取键值
     *
     * @param dragonflyKey dragonfly键
     * @param dbIndex  db索引
     * @param key      键
     * @param client   dragonfly客户端
     */
    public static void keyValue(ShellDragonflyKey dragonflyKey, Integer dbIndex, String key, ShellDragonflyClient client) {
        // string
        if (dragonflyKey.isStringKey()) {
            // 直接读取原始字节：Jedis.get(String) 用 UTF-8 解码会把非法字节替换成 U+FFFD 造成不可逆损坏。
            // 若字节序列是合法且无 XML 控制字符的 UTF-8 文本，按字符串加载；否则保留字节，
            // serializeNode 会以 0x'hex' 形式输出，导入端可字节级还原。
            byte[] bytes = client.get(dbIndex, key.getBytes(StandardCharsets.UTF_8));
            if (bytes == null) {
                dragonflyKey.valueOfString("");
            } else if (isTextSafe(bytes)) {
                dragonflyKey.valueOfString(new String(bytes, StandardCharsets.UTF_8));
            } else {
                dragonflyKey.valueOfString(bytes);
            }
        } else if (dragonflyKey.isJsonKey()) {
            String value = client.jsonGet(dbIndex, key);
            dragonflyKey.valueOfJson(value);
        } else if (dragonflyKey.isListKey()) {// list
            List<String> value = client.lrange(dbIndex, key);
            dragonflyKey.valueOfList(value);
        } else if (dragonflyKey.isHashKey()) {// hash
            Map<String, String> value = client.hgetAll(dbIndex, key);
            dragonflyKey.valueOfHash(value);
        } else if (dragonflyKey.isSetKey()) {// set
            Set<String> value = client.smembers(dbIndex, key);
            dragonflyKey.valueOfSet(value);
        } else if (dragonflyKey.isZSetKey()) { // zset
            List<String> value = client.zrange(dbIndex, key);
            List<Double> scores = client.zmscore_ext(dbIndex, key, ArrayUtil.toArray(value, String.class));
            dragonflyKey.valueOfZSet(value, scores);
        } else if (dragonflyKey.isStreamKey()) {// stream
            dragonflyKey.valueOfStream(client.xrange(dbIndex, key));
        }
    }

    /**
     * 获取键对象信息
     *
     * @param dragonflyKey dragonfly键
     * @param dbIndex  db索引
     * @param key      键
     * @param client   dragonfly客户端
     */
    public static void keyObject(ShellDragonflyKey dragonflyKey, Integer dbIndex, String key, ShellDragonflyClient client) {
        Long objectRefcount = client.objectRefcount(dbIndex, key);
        Long objectIdletime = client.objectIdletime(dbIndex, key);
        String objectEncoding = client.objectEncoding(dbIndex, key);
        dragonflyKey.setObjectIdletime(objectIdletime);
        dragonflyKey.setObjectRefcount(objectRefcount);
        dragonflyKey.setObjectedEncoding(objectEncoding);
    }

    /**
     * 扫描键
     *
     * @param dbIndex 数据库索引
     * @param cursor  光标
     * @param params  参数
     * @param client  dragonfly客户端
     * @return 扫描结果
     */
    public static ShellDragonflyScanResult scanKeys(Integer dbIndex, String cursor, ScanParams params, ShellDragonflyClient client) {
        // 开始时间
        long start = System.currentTimeMillis();
        // 扫描
        ScanResult<String> result = client.scan(dbIndex, cursor, params);
        ShellDragonflyScanResult scanResult = new ShellDragonflyScanResult();
        if (result == null) {
            return scanResult;
        }
        // 设置游标
        scanResult.setCursor(result.getCursor());
        // 获取游标结果
        List<String> keys = result.getResult();
        // 批量获取键类型
        List<ShellDragonflyKeyType> types = keyType(dbIndex, keys, client);
        if (types == null) {
            throw new RuntimeException(I18nHelper.getKeyTypeFail());
        }
        // 结束时间
        long end = System.currentTimeMillis();
        // 加载耗时
        short loadTime = (short) (end - start);
        // 处理键
        List<ShellDragonflyKey> dragonflyKeys = new ArrayList<>(keys.size());
        for (int i = 0; i < keys.size(); i++) {
            ShellDragonflyKey dragonflyKey = initKey(dbIndex, keys.get(i), types.get(i));
            if (dragonflyKey != null) {
                dragonflyKey.setLoadTime(loadTime);
                dragonflyKeys.add(dragonflyKey);
            }
        }
        scanResult.setKeys(dragonflyKeys);
        return scanResult;
    }

    /**
     * 扫描键，简单模式
     *
     * @param dbIndex 数据库索引
     * @param cursor  光标
     * @param params  参数
     * @param client  dragonfly客户端
     * @return 扫描结果
     */
    public static ShellDragonflyScanSimpleResult scanKeysSimple(Integer dbIndex, String cursor, ScanParams params, ShellDragonflyClient client) {
        // 扫描
        ScanResult<String> result = client.scan(dbIndex, cursor, params);
        ShellDragonflyScanSimpleResult scanResult = new ShellDragonflyScanSimpleResult();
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
     * @param client  dragonfly客户端
     * @param pattern 键模式
     * @param limit   最大限制
     * @return 键列表
     */
    public static List<String> scanKeys(Integer dbIndex, ShellDragonflyClient client, String pattern, int limit) {
        ScanParams params = new ScanParams();
        params.count(limit);
        params.match(pattern);
        ShellDragonflyScanSimpleResult result = scanKeysSimple(dbIndex, null, params, client);
        return result.getKeys();
    }

    /**
     * 统计键
     *
     * @param dbIndex 数据库索引
     * @param cursor  光标
     * @param params  参数
     * @param client  dragonfly客户端
     * @return 本次键数量
     */
    public static ShellDragonflyCountResult countKeys(Integer dbIndex, String cursor, ScanParams params, ShellDragonflyClient client) {
        // 扫描
        ScanResult<String> result = client.scan(dbIndex, cursor, params);
        ShellDragonflyCountResult countResult = new ShellDragonflyCountResult();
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
     * @param client  dragonfly客户端
     * @return 本次键数量
     */
    public static ShellDragonflyDeleteResult deleteKeys(Integer dbIndex, String cursor, ScanParams params, ShellDragonflyClient client) {
        // 扫描
        ScanResult<String> result = client.scan(dbIndex, cursor, params);
        ShellDragonflyDeleteResult countResult = new ShellDragonflyDeleteResult();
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
     * @param client  dragonfly客户端
     * @return 键列表
     */
    public static List<ShellDragonflyKey> allKeys(Integer dbIndex, String pattern, ShellDragonflyClient client) {
        // 开始时间
        long start = System.currentTimeMillis();
        // 获取键列表
        Set<String> keys = client.keys(dbIndex, pattern);
        // 批量获取键类型
        List<ShellDragonflyKeyType> types = keyType(dbIndex, keys, client);
        if (types == null) {
            throw new RuntimeException(I18nResourceBundle.i18nString("base.get", "base.keyType", "base.fail"));
        }
        // 结束时间
        long end = System.currentTimeMillis();
        // 加载耗时
        short loadTime = (short) (end - start);
        // 处理键
        List<ShellDragonflyKey> dragonflyKeys = new ArrayList<>(keys.size());
        for (int i = 0; i < keys.size(); i++) {
            ShellDragonflyKey dragonflyKey = initKey(dbIndex, CollectionUtil.get(keys, i), types.get(i));
            dragonflyKey.setLoadTime(loadTime);
            dragonflyKeys.add(dragonflyKey);
        }
        return dragonflyKeys;
    }

    /**
     * 获取键
     *
     * @param dbIndex   db索引
     * @param key       键
     * @param ttl       是否获取ttl
     * @param loadValue 是否加载值
     * @param client    dragonfly客户端
     * @return dragonfly键
     */
    public static ShellDragonflyKey getKey(int dbIndex, String key, boolean ttl, boolean loadValue, ShellDragonflyClient client) {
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
     * @param client         dragonfly客户端
     * @return dragonfly键
     */
    public static ShellDragonflyKey getKey(int dbIndex, String key, boolean ttl, boolean objectEncoding, boolean loadValue, ShellDragonflyClient client) {
        // 开始时间
        long start = System.currentTimeMillis();
        // 初始化键
        ShellDragonflyKey dragonflyKey = initKey(dbIndex, key, keyType(dbIndex, key, client));
        if (dragonflyKey == null) {
            return null;
        }
        // ttl
        if (ttl) {
            dragonflyKey.setTtl(client.ttl(dbIndex, key));
        }
        // 对象编码
        if (objectEncoding) {
            dragonflyKey.setObjectedEncoding(client.objectEncoding(dbIndex, key));
        }
        // 值
        if (loadValue) {
            keyValue(dragonflyKey, dbIndex, key, client);
        }
        // 结束时间
        long end = System.currentTimeMillis();
        // 加载耗时
        long loadTime = end - start;
        dragonflyKey.setLoadTime((short) loadTime);
        return dragonflyKey;
    }

    /**
     * 初始化键
     *
     * @param dbIndex db索引
     * @param key     键名称
     * @param type    键类型
     * @return dragonfly键
     */
    public static ShellDragonflyKey initKey(int dbIndex, String key, ShellDragonflyKeyType type) {
        // 创建键
        ShellDragonflyKey dragonflyKey = null;
        switch (type) {
            case ShellDragonflyKeyType.STRING,
                 ShellDragonflyKeyType.JSON,
                 ShellDragonflyKeyType.LIST,
                 ShellDragonflyKeyType.SET,
                 ShellDragonflyKeyType.ZSET,
                 ShellDragonflyKeyType.HASH,
                 ShellDragonflyKeyType.STREAM -> dragonflyKey = new ShellDragonflyKey();
            case null, default -> JulLog.warn("type:{} is not support!", type);
        }
        // 处理键
        if (dragonflyKey != null) {
            dragonflyKey.type(type);
            dragonflyKey.setKey(key);
            dragonflyKey.setDbIndex(dbIndex);
        }
        return dragonflyKey;
    }

    /**
     * 获取键类型
     *
     * @param dbIndex 数据库索引
     * @param key     键
     * @param client  dragonfly客户端
     * @return 结果
     */
    public static ShellDragonflyKeyType keyType(Integer dbIndex, String key, ShellDragonflyClient client) {
        try {
            String type = client.type(dbIndex, key);
            return ShellDragonflyKeyType.valueOfType(type);
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyKeyUtil.", ex);
        }
        return null;
    }

    /**
     * 获取键统计值
     *
     * @param dbIndex 数据库索引
     * @param key     键
     * @param client  dragonfly客户端
     * @return 统计值
     */
    public static Long count(Integer dbIndex, String key, ShellDragonflyClient client) {
        try {
            return client.pfcount(dbIndex, key);
        } catch (Exception ex) {
            if (!StringUtil.containsAny(ex.getMessage(), "WRONGTYPE Key is not a valid HyperLogLog string value")) {
                JulLog.warn("Unexpected error in ShellDragonflyKeyUtil.", ex);
            }
        }
        return null;
    }

    /**
     * 是否统计值
     *
     * @param dbIndex 数据库索引
     * @param key     键
     * @param client  dragonfly客户端
     * @return 结果
     */
    public static boolean isHylog(Integer dbIndex, String key, ShellDragonflyClient client) {
        try {
            client.pfcount(dbIndex, key);
            return true;
        } catch (Exception ex) {
            if (!StringUtil.containsAny(ex.getMessage(), "WRONGTYPE Key is not a valid HyperLogLog string value")) {
                JulLog.warn("Unexpected error in ShellDragonflyKeyUtil.", ex);
            }
        }
        return false;
    }

    /**
     * 获取键类型
     *
     * @param dbIndex 数据库索引
     * @param keys    键
     * @param client  dragonfly客户端
     * @return 结果
     */
    public static List<ShellDragonflyKeyType> keyType(Integer dbIndex, Collection<String> keys, ShellDragonflyClient client) {
        try {
            List<String> types = client.typeMulti(dbIndex, keys);
            if (types.size() == keys.size()) {
                List<ShellDragonflyKeyType> list = new ArrayList<>();
                for (String type : types) {
                    list.add(ShellDragonflyKeyType.valueOfType(type));
                }
                return list;
            }
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyKeyUtil.", ex);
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
    public static List<ShellDragonflyKey> getKeys(ShellDragonflyClient client, int dbIndex, String pattern, List<String> existingKeys, int limit) {
        // 当前光标
        String cursor = null;
        // 扫描参数
        ScanParams params = new ScanParams();
        params.match(pattern);
        // 全部节点
        List<ShellDragonflyKey> allKeys = new ArrayList<>();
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
            ShellDragonflyScanResult result = ShellDragonflyKeyUtil.scanKeys(dbIndex, cursor, params, client);
            // 添加到集合
            List<ShellDragonflyKey> keys = result.getKeys();
            if (CollectionUtil.isNotEmpty(keys)) {
                if (existingKeys.isEmpty()) {
                    allKeys.addAll(keys);
                    count += keys.size();
                } else {
                    for (ShellDragonflyKey key : keys) {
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
