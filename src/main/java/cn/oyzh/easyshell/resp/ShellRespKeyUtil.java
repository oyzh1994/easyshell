package cn.oyzh.easyshell.resp;

import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.ArrayUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.HexUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.resp.batch.ShellRespCountResult;
import cn.oyzh.easyshell.resp.batch.ShellRespDeleteResult;
import cn.oyzh.easyshell.resp.batch.ShellRespScanSimpleResult;
import cn.oyzh.easyshell.resp.key.ShellRespHashValue;
import cn.oyzh.easyshell.resp.key.ShellRespJsonValue;
import cn.oyzh.easyshell.resp.key.ShellRespKey;
import cn.oyzh.easyshell.resp.key.ShellRespListValue;
import cn.oyzh.easyshell.resp.key.ShellRespSetValue;
import cn.oyzh.easyshell.resp.key.ShellRespStreamValue;
import cn.oyzh.easyshell.resp.key.ShellRespStringValue;
import cn.oyzh.easyshell.resp.key.ShellRespZSetValue;
import cn.oyzh.easyshell.resp.key.ShellRespVectorSetValue;
import cn.oyzh.easyshell.util.resp.ShellRespVectorUtil;
import cn.oyzh.i18n.I18nResourceBundle;
import cn.oyzh.i18n.I18nHelper;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import cn.oyzh.easyshell.resp.ShellRespStreamEntryId;
import cn.oyzh.easyshell.resp.ShellRespScanParams;
import cn.oyzh.easyshell.resp.ShellRespScanResult;
import cn.oyzh.easyshell.resp.ShellRespStreamEntry;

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
 * @since 2027-01-01
 */

public class ShellRespKeyUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellRespKeyUtil() {
    }

    // /**
    //  * 是否被过滤
    //  *
    //  * @param key     键名称
    //  * @param filters 过滤配置列表
    //  * @return 结果
    //  */
    // public static boolean isFiltered(String key, List<RespFilter> filters) {
    //     if (CollectionUtil.isEmpty(filters) || key == null) {
    //         return false;
    //     }
    //     // 匹配结果
    //     for (RespFilter filter : filters) {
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
    //  * @param respKey redis键
    //  * @return 序列化内容
    //  */
    // public static String serializeNode(ShellRespKey respKey) {
    //     return serializeNode(respKey, true);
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
     * @param respKey redis键
     * @return 序列化内容
     */
    public static String serializeNode(ShellRespKey respKey) {
        String result = null;
        // string
        if (respKey.isStringKey()) {
            ShellRespStringValue stringValue = respKey.asStringValue();
            Object val = stringValue.getValue();
            // 二进制值统一用 0x'hex' 表示，避免裸控制字符写入 XML/CSV 造成解析失败。
            // 不再依赖 objectEncoding（短二进制是 embstr 而非 raw，原判断会漏掉）。
            if (val instanceof byte[] bytes) {
                return "0x'" + HexUtil.bytesToHex(bytes) + "'";
            }
            if (val instanceof String s) {
                result = s;
            }
        } else if (respKey.isJsonKey()) {
            ShellRespJsonValue stringValue = respKey.asJsonValue();
            result = stringValue.getValue();
        } else if (respKey.isListKey()) { // list
            ShellRespListValue value = respKey.asListValue();
            List<ShellRespListValue.RespListRow> rows = value.getValue();
            if (CollectionUtil.isEmpty(rows)) {
                return null;
            }
            List<Map<String, Object>> list = new ArrayList<>(rows.size());
            for (ShellRespListValue.RespListRow row : rows) {
                Map<String, Object> map = new HashMap<>();
                map.put("value", row.getValue());
                list.add(map);
            }
            result = JSONUtil.toJson(list);
        } else if (respKey.isSetKey()) {  // set
            ShellRespSetValue value = respKey.asSetValue();
            List<ShellRespSetValue.RespSetRow> rows = value.getValue();
            if (CollectionUtil.isEmpty(rows)) {
                return null;
            }
            List<Map<String, Object>> list = new ArrayList<>(rows.size());
            for (ShellRespSetValue.RespSetRow row : rows) {
                Map<String, Object> map = new HashMap<>();
                map.put("value", row.getValue());
                list.add(map);
            }
            result = JSONUtil.toJson(list);
        } else if (respKey.isZSetKey()) {   // zset
            ShellRespZSetValue value = respKey.asZSetValue();
            List<ShellRespZSetValue.RespZSetRow> rows = value.getValue();
            if (CollectionUtil.isEmpty(rows)) {
                return null;
            }
            List<Map<String, Object>> list = new ArrayList<>(rows.size());
            for (ShellRespZSetValue.RespZSetRow row : rows) {
                Map<String, Object> map = new HashMap<>();
                map.put("value", row.getValue());
                map.put("score", row.getScore());
                list.add(map);
            }
            result = JSONUtil.toJson(list);
        } else if (respKey.isVectorKey()) {  // vector
            ShellRespVectorSetValue value = respKey.asVectorSetValue();
            List<ShellRespVectorSetValue.RespVectorRow> rows = value.getValue();
            if (CollectionUtil.isEmpty(rows)) {
                return null;
            }
            List<Map<String, Object>> list = new ArrayList<>(rows.size());
            for (ShellRespVectorSetValue.RespVectorRow row : rows) {
                Map<String, Object> map = new HashMap<>();
                map.put("value", row.getValue());
                map.put("vector", row.getVector());
                map.put("attributes", row.getAttributes());
                list.add(map);
            }
            result = JSONUtil.toJson(list);
        } else if (respKey.isStreamKey()) {  // stream
            ShellRespStreamValue value = respKey.asStreamValue();
            List<ShellRespStreamValue.RespStreamRow> rows = value.getValue();
            if (CollectionUtil.isEmpty(rows)) {
                return null;
            }
            List<Map<String, Object>> list = new ArrayList<>(rows.size());
            for (ShellRespStreamValue.RespStreamRow row : rows) {
                Map<String, Object> map = new HashMap<>();
                map.put("id", row.getId());
                map.put("value", row.getValue());
                list.add(map);
            }
            result = JSONUtil.toJson(list);
        } else if (respKey.isHashKey()) {   // hash
            ShellRespHashValue value = respKey.asHashValue();
            List<ShellRespHashValue.RespHashRow> rows = value.getValue();
            if (CollectionUtil.isEmpty(rows)) {
                return null;
            }
            List<Map<String, Object>> list = new ArrayList<>(rows.size());
            for (ShellRespHashValue.RespHashRow row : rows) {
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
    public static ShellRespKey deserializeNode(ShellRespKeyType type, String value) {
        // string
        if (type == ShellRespKeyType.STRING) {
            ShellRespKey respKey = new ShellRespKey();
            respKey.setType(ShellRespKeyType.STRING);
            if (StringUtil.startWith(value, "0x'")) {
                value = value.substring(3, value.length() - 1);
                byte[] bytes = HexUtil.decodeHexStr(value);
                respKey.valueOfString(bytes);
            } else {
                respKey.valueOfString(value == null ? "" : value);
            }
            return respKey;
        }

        // json
        if (type == ShellRespKeyType.JSON) {
            ShellRespKey respKey = new ShellRespKey();
            respKey.setType(ShellRespKeyType.JSON);
            respKey.valueOfJson(value == null ? "" : value);
            return respKey;
        }

        // list
        if (type == ShellRespKeyType.LIST) {
            ShellRespKey respKey = new ShellRespKey();
            respKey.setType(ShellRespKeyType.LIST);
            List<String> list = new ArrayList<>();
            if (StringUtil.isNotBlank(value)) {
                JSONArray array = JSONUtil.parseArray(value);
                for (int i = 0; i < array.size(); i++) {
                    list.add(array.getJSONObject(i).getString("value"));
                }
            }
            respKey.valueOfList(list);
            return respKey;
        }

        // set
        if (type == ShellRespKeyType.SET) {
            ShellRespKey respKey = new ShellRespKey();
            respKey.setType(ShellRespKeyType.SET);
            Set<String> list = new HashSet<>();
            if (StringUtil.isNotBlank(value)) {
                JSONArray array = JSONUtil.parseArray(value);
                for (int i = 0; i < array.size(); i++) {
                    list.add(array.getJSONObject(i).getString("value"));
                }
            }
            respKey.valueOfSet(list);
            return respKey;
        }

        // zset
        if (type == ShellRespKeyType.ZSET) {
            ShellRespKey respKey = new ShellRespKey();
            respKey.setType(ShellRespKeyType.ZSET);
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
            respKey.valueOfZSet(list1, list2);
            return respKey;
        }

        // hash
        if (type == ShellRespKeyType.HASH) {
            ShellRespKey respKey = new ShellRespKey();
            respKey.setType(ShellRespKeyType.HASH);
            Map<String, String> map = new HashMap<>();
            if (StringUtil.isNotBlank(value)) {
                JSONArray array = JSONUtil.parseArray(value);
                for (int i = 0; i < array.size(); i++) {
                    JSONObject object = array.getJSONObject(i);
                    map.put(object.getString("field"), object.getString("value"));
                }
            }
            respKey.valueOfHash(map);
            return respKey;
        }

        // vector
        if (type == ShellRespKeyType.VECTOR) {
            ShellRespKey respKey = new ShellRespKey();
            respKey.setType(ShellRespKeyType.VECTOR);
            List<ShellRespVectorSetValue.RespVectorRow> list = new ArrayList<>();
            Integer dimension = null;
            if (StringUtil.isNotBlank(value)) {
                JSONArray array = JSONUtil.parseArray(value);
                for (int i = 0; i < array.size(); i++) {
                    JSONObject object = array.getJSONObject(i);
                    String vector = object.getString("vector");
                    float[] parsed = ShellRespVectorUtil.parseVector(vector);
                    if (parsed != null) {
                        if (dimension == null) {
                            dimension = parsed.length;
                        }
                        if (parsed.length != dimension) {
                            return null;
                        }
                    }
                    list.add(new ShellRespVectorSetValue.RespVectorRow(object.getString("value"), vector, object.getString("attributes")));
                }
            }
            respKey.valueOfVector(dimension, list);
            return respKey;
        }

        // stream
        if (type == ShellRespKeyType.STREAM) {
            ShellRespKey respKey = new ShellRespKey();
            respKey.setType(ShellRespKeyType.STREAM);
            List<ShellRespStreamEntry> list = new ArrayList<>();
            if (StringUtil.isNotBlank(value)) {
                JSONArray array = JSONUtil.parseArray(value);
                for (int i = 0; i < array.size(); i++) {
                    JSONObject object = array.getJSONObject(i);
                    ShellRespStreamEntryId id = new ShellRespStreamEntryId(object.getString("id"));
                    String fields = object.getString("value");
                    Map<String, String> fieldMap;
                    if (StringUtil.isNotBlank(fields)) {
                        // 有内容才解析字段 JSON；空白时用空 Map，避免 xadd 参数不足
                        fieldMap = JSONUtil.toBean(fields, HashMap.class);
                    } else {
                        fieldMap = new HashMap<>();
                    }
                    ShellRespStreamEntry entry = new ShellRespStreamEntry(id, fieldMap);
                    list.add(entry);
                }
            }
            respKey.valueOfStream(list);
            return respKey;
        }
        return null;
    }

    /**
     * 创建键
     *
     * @param respKey redis键
     * @param dbIndex  db索引
     * @param client   redis客户端
     */
    public static void createKey(ShellRespKey respKey, Integer dbIndex, ShellRespClient client) {
        if (respKey == null || client == null) {
            return;
        }
        String key = respKey.getKey();
        // string
        if (respKey.isStringKey()) {
            Object value = respKey.asStringValue().getValue();
            // 二进制字符串键必须走 byte[] 重载，强转 String 会 ClassCastException
            if (value instanceof byte[] bytes) {
                client.set(dbIndex, key.getBytes(StandardCharsets.UTF_8), bytes);
            } else {
                client.set(dbIndex, key, value == null ? "" : value.toString());
            }
        } else if (respKey.isJsonKey()) {
            client.jsonSet(dbIndex, key, respKey.asJsonValue().getValue());
        } else if (respKey.isListKey()) {// list
            ShellRespListValue value = respKey.asListValue();
            List<ShellRespListValue.RespListRow> rows = value.getValue();
            String[] arr;
            if (CollectionUtil.isEmpty(rows)) {
                arr = new String[]{""};
            } else {
                List<String> list = rows.parallelStream().map(ShellRespListValue.RespListRow::getValue).collect(Collectors.toList());
                arr = ArrayUtil.toArray(list, String.class);
            }
            // 列表按 LRANGE 顺序序列化，重建必须用 rpush 保持原顺序
            client.rpush(dbIndex, key, arr);
        } else if (respKey.isSetKey()) {// set
            ShellRespSetValue value = respKey.asSetValue();
            List<ShellRespSetValue.RespSetRow> rows = value.getValue();
            String[] arr;
            if (CollectionUtil.isEmpty(rows)) {
                arr = new String[]{""};
            } else {
                List<String> list = rows.parallelStream().map(ShellRespSetValue.RespSetRow::getValue).collect(Collectors.toList());
                arr = ArrayUtil.toArray(list, String.class);
            }
            client.sadd(dbIndex, key, arr);
        } else if (respKey.isZSetKey()) {// zset
            ShellRespZSetValue value = respKey.asZSetValue();
            List<ShellRespZSetValue.RespZSetRow> rows = value.getValue();
            Map<String, Double> scoreMembers;
            if (CollectionUtil.isEmpty(rows)) {
                scoreMembers = Collections.emptyMap();
            } else {
                scoreMembers = new HashMap<>();
                for (ShellRespZSetValue.RespZSetRow row : rows) {
                    scoreMembers.put(row.getValue(), row.getScore());
                }
            }
            client.zadd(dbIndex, key, scoreMembers);
        } else if (respKey.isHashKey()) {// hash
            ShellRespHashValue value = respKey.asHashValue();
            List<ShellRespHashValue.RespHashRow> rows = value.getValue();
            Map<String, String> hash;
            if (CollectionUtil.isEmpty(rows)) {
                hash = Collections.emptyMap();
            } else {
                hash = new HashMap<>();
                for (ShellRespHashValue.RespHashRow row : rows) {
                    hash.put(row.getField(), row.getValue());
                }
            }
            client.hmset(dbIndex, key, hash);
        } else if (respKey.isVectorKey()) {// vector
            ShellRespVectorSetValue value = respKey.asVectorSetValue();
            List<ShellRespVectorSetValue.RespVectorRow> rows = value.getValue();
            if (CollectionUtil.isNotEmpty(rows)) {
                for (ShellRespVectorSetValue.RespVectorRow row : rows) {
                    float[] vector = ShellRespVectorUtil.parseVector(row.getVector());
                    if (vector == null) {
                        continue;
                    }
                    client.vadd(dbIndex, key, vector, row.getValue(), row.getAttributes());
                }
            }
        } else if (respKey.isStreamKey()) {// stream
            ShellRespStreamValue value = respKey.asStreamValue();
            List<ShellRespStreamValue.RespStreamRow> rows = value.getValue();
            if (CollectionUtil.isNotEmpty(rows)) {
                for (ShellRespStreamValue.RespStreamRow row : rows) {
                    client.xadd(dbIndex, key, row.getStreamId(), row.getFields());
                }
            }
        }
    }

    /**
     * 获取键值
     *
     * @param respKey redis键
     * @param dbIndex  db索引
     * @param key      键
     * @param client   redis客户端
     */
    public static void keyValue(ShellRespKey respKey, Integer dbIndex, String key, ShellRespClient client) {
        // string
        if (respKey.isStringKey()) {
            // 直接读取原始字节：Jedis.get(String) 用 UTF-8 解码会把非法字节替换成 U+FFFD 造成不可逆损坏。
            // 若字节序列是合法且无 XML 控制字符的 UTF-8 文本，按字符串加载；否则保留字节，
            // serializeNode 会以 0x'hex' 形式输出，导入端可字节级还原。
            byte[] bytes = client.get(dbIndex, key.getBytes(StandardCharsets.UTF_8));
            if (bytes == null) {
                respKey.valueOfString("");
            } else if (isTextSafe(bytes)) {
                respKey.valueOfString(new String(bytes, StandardCharsets.UTF_8));
            } else {
                respKey.valueOfString(bytes);
            }
        } else if (respKey.isJsonKey()) {
            String value = client.jsonGet(dbIndex, key);
            respKey.valueOfJson(value);
        } else if (respKey.isListKey()) {// list
            List<String> value = client.lrange(dbIndex, key);
            respKey.valueOfList(value);
        } else if (respKey.isHashKey()) {// hash
            Map<String, String> value = client.hgetAll(dbIndex, key);
            respKey.valueOfHash(value);
        } else if (respKey.isSetKey()) {// set
            Set<String> value = client.smembers(dbIndex, key);
            respKey.valueOfSet(value);
        } else if (respKey.isZSetKey()) { // zset
            List<String> value = client.zrange(dbIndex, key);
            List<Double> scores = client.zmscore_ext(dbIndex, key, ArrayUtil.toArray(value, String.class));
            respKey.valueOfZSet(value, scores);
        } else if (respKey.isVectorKey()) {// vector
            long card = client.vcard(dbIndex, key);
            int dimension = (int) client.vdim(dbIndex, key);
            List<ShellRespVectorSetValue.RespVectorRow> rows = new ArrayList<>();
            if (card > 0) {
                List<String> members = client.vrandmember(dbIndex, key, (int) Math.min(card, Integer.MAX_VALUE));
                if (CollectionUtil.isNotEmpty(members)) {
                    for (String member : members) {
                        List<Double> vector = client.vemb(dbIndex, key, member);
                        String attributes = client.vgetattr(dbIndex, key, member);
                        rows.add(new ShellRespVectorSetValue.RespVectorRow(member, ShellRespVectorUtil.formatVector(vector), attributes));
                    }
                }
            }
            respKey.valueOfVector(dimension, rows);
        } else if (respKey.isStreamKey()) {// stream
            respKey.valueOfStream(client.xrange(dbIndex, key));
        }
    }

    /**
     * 获取键对象信息
     *
     * @param respKey redis键
     * @param dbIndex  db索引
     * @param key      键
     * @param client   redis客户端
     */
    public static void keyObject(ShellRespKey respKey, Integer dbIndex, String key, ShellRespClient client) {
        Long objectRefcount = client.objectRefcount(dbIndex, key);
        Long objectIdletime = client.objectIdletime(dbIndex, key);
        String objectEncoding = client.objectEncoding(dbIndex, key);
        respKey.setObjectIdletime(objectIdletime);
        respKey.setObjectRefcount(objectRefcount);
        respKey.setObjectedEncoding(objectEncoding);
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
    public static cn.oyzh.easyshell.resp.batch.ShellRespScanResult scanKeys(Integer dbIndex, String cursor, ShellRespScanParams params, ShellRespClient client) {
        // 开始时间
        long start = System.currentTimeMillis();
        // 扫描
        ShellRespScanResult<String> result = client.scan(dbIndex, cursor, params);
        cn.oyzh.easyshell.resp.batch.ShellRespScanResult scanResult = new cn.oyzh.easyshell.resp.batch.ShellRespScanResult();
        if (result == null) {
            return scanResult;
        }
        // 设置游标
        scanResult.setCursor(result.getCursor());
        // 获取游标结果
        List<String> keys = result.getResult();
        // 批量获取键类型
        List<ShellRespKeyType> types = keyType(dbIndex, keys, client);
        if (types == null) {
            throw new RuntimeException(I18nHelper.getKeyTypeFail());
        }
        // 结束时间
        long end = System.currentTimeMillis();
        // 加载耗时
        short loadTime = (short) (end - start);
        // 处理键
        List<ShellRespKey> respKeys = new ArrayList<>(keys.size());
        for (int i = 0; i < keys.size(); i++) {
            ShellRespKey respKey = initKey(dbIndex, keys.get(i), types.get(i));
            if (respKey != null) {
                respKey.setLoadTime(loadTime);
                respKeys.add(respKey);
            }
        }
        scanResult.setKeys(respKeys);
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
    public static ShellRespScanSimpleResult scanKeysSimple(Integer dbIndex, String cursor, ShellRespScanParams params, ShellRespClient client) {
        // 扫描
        ShellRespScanResult<String> result = client.scan(dbIndex, cursor, params);
        ShellRespScanSimpleResult scanResult = new ShellRespScanSimpleResult();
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
    public static List<String> scanKeys(Integer dbIndex, ShellRespClient client, String pattern, int limit) {
        ShellRespScanParams params = new ShellRespScanParams();
        params.count(limit);
        params.match(pattern);
        ShellRespScanSimpleResult result = scanKeysSimple(dbIndex, null, params, client);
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
    public static ShellRespCountResult countKeys(Integer dbIndex, String cursor, ShellRespScanParams params, ShellRespClient client) {
        // 扫描
        ShellRespScanResult<String> result = client.scan(dbIndex, cursor, params);
        ShellRespCountResult countResult = new ShellRespCountResult();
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
    public static ShellRespDeleteResult deleteKeys(Integer dbIndex, String cursor, ShellRespScanParams params, ShellRespClient client) {
        // 扫描
        ShellRespScanResult<String> result = client.scan(dbIndex, cursor, params);
        ShellRespDeleteResult countResult = new ShellRespDeleteResult();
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
    public static List<ShellRespKey> allKeys(Integer dbIndex, String pattern, ShellRespClient client) {
        // 开始时间
        long start = System.currentTimeMillis();
        // 获取键列表
        Set<String> keys = client.keys(dbIndex, pattern);
        // 批量获取键类型
        List<ShellRespKeyType> types = keyType(dbIndex, keys, client);
        if (types == null) {
            throw new RuntimeException(I18nResourceBundle.i18nString("base.get", "base.keyType", "base.fail"));
        }
        // 结束时间
        long end = System.currentTimeMillis();
        // 加载耗时
        short loadTime = (short) (end - start);
        // 处理键
        List<ShellRespKey> respKeys = new ArrayList<>(keys.size());
        for (int i = 0; i < keys.size(); i++) {
            ShellRespKey respKey = initKey(dbIndex, CollectionUtil.get(keys, i), types.get(i));
            respKey.setLoadTime(loadTime);
            respKeys.add(respKey);
        }
        return respKeys;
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
    public static ShellRespKey getKey(int dbIndex, String key, boolean ttl, boolean loadValue, ShellRespClient client) {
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
    public static ShellRespKey getKey(int dbIndex, String key, boolean ttl, boolean objectEncoding, boolean loadValue, ShellRespClient client) {
        // 开始时间
        long start = System.currentTimeMillis();
        // 初始化键
        ShellRespKey respKey = initKey(dbIndex, key, keyType(dbIndex, key, client));
        if (respKey == null) {
            return null;
        }
        // ttl
        if (ttl) {
            respKey.setTtl(client.ttl(dbIndex, key));
        }
        // 对象编码
        if (objectEncoding) {
            respKey.setObjectedEncoding(client.objectEncoding(dbIndex, key));
        }
        // 值
        if (loadValue) {
            keyValue(respKey, dbIndex, key, client);
        }
        // 结束时间
        long end = System.currentTimeMillis();
        // 加载耗时
        long loadTime = end - start;
        respKey.setLoadTime((short) loadTime);
        return respKey;
    }

    /**
     * 初始化键
     *
     * @param dbIndex db索引
     * @param key     键名称
     * @param type    键类型
     * @return redis键
     */
    public static ShellRespKey initKey(int dbIndex, String key, ShellRespKeyType type) {
        // 创建键
        ShellRespKey respKey = null;
        switch (type) {
            case ShellRespKeyType.STRING,
                 ShellRespKeyType.JSON,
                 ShellRespKeyType.VECTOR,
                 ShellRespKeyType.LIST,
                 ShellRespKeyType.SET,
                 ShellRespKeyType.ZSET,
                 ShellRespKeyType.HASH,
                 ShellRespKeyType.STREAM -> respKey = new ShellRespKey();
            case null, default -> JulLog.warn("type:{} is not support!", type);
        }
        // 处理键
        if (respKey != null) {
            respKey.type(type);
            respKey.setKey(key);
            respKey.setDbIndex(dbIndex);
        }
        return respKey;
    }

    /**
     * 获取键类型
     *
     * @param dbIndex 数据库索引
     * @param key     键
     * @param client  redis客户端
     * @return 结果
     */
    public static ShellRespKeyType keyType(Integer dbIndex, String key, ShellRespClient client) {
        try {
            String type = client.type(dbIndex, key);
            return ShellRespKeyType.valueOfType(type);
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
    public static Long count(Integer dbIndex, String key, ShellRespClient client) {
        try {
            return client.pfcount(dbIndex, key);
        } catch (Exception ex) {
            if (!ShellRespHelper.isWrongType(ex)) {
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
    public static boolean isHylog(Integer dbIndex, String key, ShellRespClient client) {
        try {
            client.pfcount(dbIndex, key);
            return true;
        } catch (Exception ex) {
            if (!ShellRespHelper.isWrongType(ex)) {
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
    public static List<ShellRespKeyType> keyType(Integer dbIndex, Collection<String> keys, ShellRespClient client) {
        try {
            List<String> types = client.typeMulti(dbIndex, keys);
            if (types.size() == keys.size()) {
                List<ShellRespKeyType> list = new ArrayList<>();
                for (String type : types) {
                    list.add(ShellRespKeyType.valueOfType(type));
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
    public static List<ShellRespKey> getKeys(ShellRespClient client, int dbIndex, String pattern, List<String> existingKeys, int limit) {
        // 当前光标
        String cursor = null;
        // 扫描参数
        ShellRespScanParams params = new ShellRespScanParams();
        params.match(pattern);
        // 全部节点
        List<ShellRespKey> allKeys = new ArrayList<>();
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
            cn.oyzh.easyshell.resp.batch.ShellRespScanResult result = ShellRespKeyUtil.scanKeys(dbIndex, cursor, params, client);
            // 添加到集合
            List<ShellRespKey> keys = result.getKeys();
            if (CollectionUtil.isNotEmpty(keys)) {
                if (existingKeys.isEmpty()) {
                    allKeys.addAll(keys);
                    count += keys.size();
                } else {
                    for (ShellRespKey key : keys) {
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
