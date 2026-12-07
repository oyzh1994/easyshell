package cn.oyzh.easyshell.util.mongo;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.Base64Util;
import cn.oyzh.common.util.TextUtil;
import cn.oyzh.easyshell.mongo.column.MongoColumn;
import cn.oyzh.easyshell.mongo.function.MongoFunction;
import cn.oyzh.easyshell.mongo.record.MongoRecord;
import cn.oyzh.easyshell.mongo.record.MongoRecordProperty;
import org.bson.BsonDecimal128;
import org.bson.BsonMaxKey;
import org.bson.BsonMinKey;
import org.bson.BsonRegularExpression;
import org.bson.BsonTimestamp;
import org.bson.BsonBinary;
import org.bson.BsonObjectId;
import org.bson.types.Binary;
import org.bson.types.Code;
import org.bson.types.Decimal128;
import org.bson.types.MaxKey;
import org.bson.types.MinKey;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * @author oyzh
 * @since 2026-06-29
 */
public class ShellMongoDataUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellMongoDataUtil() {
    }

    //    /**
    //     * 转义符号
    //     *
    //     * @param str 内容
    //     * @return 转义后的内容
    //     */
    //    public static String escapeQuotes(String str) {
    //        if (str == null) {
    //            return null;
    //        }
    //        if (str.contains("'")
    //                || str.contains("\"")
    //                || str.contains("\\")
    //                || str.contains("\r")
    //                || str.contains("\n")) {
    //            StringBuilder sb = new StringBuilder();
    //            for (char c : str.toCharArray()) {
    //                if (c == '\'') {
    //                    sb.append(c);
    //                } else if (c == '"') {
    //                    sb.append("\\\"");
    //                } else if (c == '\\') {
    //                    sb.append("\\\\");
    //                } else if (c == '\r') {
    //                    sb.append("\\r");
    //                } else if (c == '\n') {
    //                    sb.append("\\n");
    //                } else {
    //                    sb.append(c);
    //                }
    //            }
    //            return sb.toString();
    //        }
    //        return str;
    //    }

    /**
     * 转义符号
     *
     * @param str 内容
     * @return 转义后的内容
     */
    public static String escapeQuotes(String str) {
        return TextUtil.escape(str, character -> {
            if (Objects.equals(character, '"')) {
                return "'";
            }
            return null;
        });
//        if (str == null) {
//            return null;
//        }
//        if (str.contains("'")
//                || str.contains("\"")
//                || str.contains("\\")
//                || str.contains("\r")
//                || str.contains("\n")) {
//            StringBuilder sb = new StringBuilder();
//            for (char c : str.toCharArray()) {
//                if (c == '\'') {
//                    sb.append(c);
//                } else if (c == '"') {
//                    sb.append("'");
//                } else if (c == '\\') {
//                    sb.append("\\\\");
//                } else if (c == '\r') {
//                    sb.append("\\r");
//                } else if (c == '\n') {
//                    sb.append("\\n");
//                } else {
//                    sb.append(c);
//                }
//            }
//            return sb.toString();
//        }
//        return str;
    }

    /**
     * 获取记录脚本
     *
     * @param record 记录
     * @param skipId 是否跳过id
     * @return 脚本
     */
    public static String getRecordScript(MongoRecord record, boolean skipId) {
        StringBuilder builder = new StringBuilder();
        for (MongoColumn column : record.getColumns()) {
            String colName = column.getName();
            MongoRecordProperty property = (MongoRecordProperty) record.getProperty(colName);
            if (property == null) {
                continue;
            }
            if (skipId && column.is_id()) {
                continue;
            }
            Object value = column.is_id() ? property.getOriginal() : property.get();
            buildRecordData(column, value, builder, 1);
        }
        return "{" + builder.substring(1) + "\n}";
    }

    /**
     * 构建记录值
     *
     * @param value 值
     * @param deep  当前深度
     * @return 结果
     */
    public static Object buildRecordValue(Object value, int deep) {
        String type = ShellMongoUtil.getType(value);
        return buildRecordValue(value, type, deep);
    }

    /**
     * 构建记录值
     *
     * @param value 值
     * @param type  类型
     * @param deep  当前深度
     * @return 结果
     */
    public static Object buildRecordValue(Object value, String type, int deep) {
        if (value == null) {
            return null;
        }
        if ("int".equalsIgnoreCase(type)) {
            return "Int32(" + value + ")";
        }

        if ("long".equalsIgnoreCase(type)) {
            return "Long(" + value + ")";
        }

        if (value instanceof Decimal128 || value instanceof BsonDecimal128) {
            if (value == null) {
                return "NumberDecimal()";
            }
            return "NumberDecimal('" + value + "')";
        }

        if ("double".equalsIgnoreCase(type) || "boolean".equalsIgnoreCase(type)) {
            return value;
        }

        if ("decimal".equalsIgnoreCase(type)) {
            if (value == null) {
                return "NumberDecimal()";
            }
            return "NumberDecimal('" + value + "')";
        }

        if ("regex".equalsIgnoreCase(type)
                || value instanceof Pattern || value instanceof BsonRegularExpression) {
            String pattern;
            String options = "";
            if (value instanceof Pattern p) {
                pattern = p.pattern();
                options = patternOptions(p.flags());
            } else if (value instanceof BsonRegularExpression r) {
                pattern = r.getPattern();
                options = r.getOptions();
            } else {
                pattern = value == null ? "" : value.toString();
            }
            return "MongoRegex('" + escapeScriptString(pattern)
                    + "','" + escapeScriptString(options) + "')";
        }

        if ("minKey".equalsIgnoreCase(type) || value instanceof MinKey || value instanceof BsonMinKey) {
            return "MinKey()";
        }

        if ("maxKey".equalsIgnoreCase(type) || value instanceof MaxKey || value instanceof BsonMaxKey) {
            return "MaxKey()";
        }

        if ("objectid".equalsIgnoreCase(type)) {
            if (value == null) {
                return "ObjectId()";
            }
            if (value instanceof String s) {
                return "ObjectId('" + s + "')";
            }
            if (value instanceof BsonObjectId objectId) {
                value = objectId.getValue();
            }
            ObjectId id = (ObjectId) value;
            return "ObjectId('" + id.toHexString() + "')";
        }

        if (value instanceof BsonTimestamp timestamp) {
            return "Timestamp(" + timestamp.getTime() + "," + timestamp.getInc() + ")";
        }

        if ("date".equalsIgnoreCase(type)) {
            if (value == null) {
                return "ISODate()";
            }
            if (value instanceof String s) {
                return "ISODate('" + s + "')";
            }
            Date date = (Date) value;
            return "ISODate('" + ShellMongoUtil.DATE_FORMAT.format(date) + "')";
        }

        if ("binary".equalsIgnoreCase(type)) {
            if (value == null) {
                return "Binary.createFromBase64()";
            }
            byte[] bytes;
            if (value instanceof byte[] bytes1) {
                bytes = bytes1;
            } else if (value instanceof Binary binary) {
                bytes = binary.getData();
            } else if (value instanceof BsonBinary binary) {
                bytes = binary.getData();
            } else {
                bytes = new byte[]{};
            }
            return "Binary.createFromBase64('" + Base64Util.encodeToString(bytes) + "', 0)";
        }

        if ("list".equalsIgnoreCase(type)) {
            if (value instanceof String s) {
                return s;
            }
            StringBuilder sb = new StringBuilder();
            List<?> list = (List<?>) value;
            if (CollectionUtil.isNotEmpty(list)) {
                for (Object val1 : list) {
                    Object val = buildRecordValue(val1, deep + 1);
                    sb.append(",\n").repeat("\t", deep + 1).append(val);
                }
                sb = new StringBuilder(sb.substring(1));
            }
            return "[" + sb + "\n" + "\t".repeat(deep) + "]";
        }

        if ("object".equalsIgnoreCase(type)) {
            if (value instanceof String s) {
                return s;
            }
            StringBuilder sb = new StringBuilder();
            Map<String, Object> document = (Map<String, Object>) value;
            if (CollectionUtil.isNotEmpty(document)) {
                for (Map.Entry<String, Object> entry : document.entrySet()) {
                    buildRecordData(entry.getKey(), entry.getValue(), sb, deep + 1);
                }
                sb = new StringBuilder(sb.substring(1));
            }
            return "{" + sb + "\n" + "\t".repeat(deep) + "}";
        }

        if ("code".equalsIgnoreCase(type) || value instanceof Code) {
            if (value == null) {
                return "Code('')";
            }
            String code = value instanceof Code c ? c.getCode() : value.toString();
            return toCodeScript(code);
        }

        if (value != null) {
            // 处理特殊字符
            String text = value.toString().replace("\\", "\\\\");
            text = text.replace("\r", "\\r").replace("\n", "\\n");
            text = text.replace("'", "\\'");
            return "'" + text + "'";
        }
        return null;
    }

    /**
     * 转换为 MongoDB JavaScript 代码字面量。
     *
     * @param code 代码
     * @return Code(...) 表达式
     */
    public static String toCodeScript(String code) {
        return "Code('" + escapeScriptString(code) + "')";
    }

    /**
     * 转义 JavaScript 单引号字符串。
     *
     * @param value 字符串
     * @return 转义后的字符串
     */
    public static String escapeScriptString(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\")
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\t", "\\t")
                .replace("\u2028", "\\u2028")
                .replace("\u2029", "\\u2029")
                .replace("'", "\\'");
    }

    /**
     * 转换为可编辑的正则文本，格式为 /pattern/options。
     *
     * @param value 正则值
     * @return 正则文本
     */
    public static String toRegexText(Object value) {
        if (value instanceof BsonRegularExpression regex) {
            return "/" + regex.getPattern() + "/" + regex.getOptions();
        }
        if (value instanceof Pattern pattern) {
            return "/" + pattern.pattern() + "/" + patternOptions(pattern.flags());
        }
        return value == null ? "" : value.toString();
    }

    /**
     * 从可编辑正则文本还原 BSON 正则。
     *
     * @param text 正则文本
     * @return BSON 正则
     */
    public static BsonRegularExpression parseRegex(String text) {
        if (valueIsBlank(text)) {
            return new BsonRegularExpression("", "");
        }
        if (text.startsWith("/")) {
            int lastIndex = text.lastIndexOf('/');
            if (lastIndex > 0) {
                return new BsonRegularExpression(
                        text.substring(1, lastIndex), text.substring(lastIndex + 1));
            }
        }
        return new BsonRegularExpression(text, "");
    }

    /**
     * 判断是否值IsBlank
     *
     * @param value 值
     * @return 是否满足条件
     */
    private static boolean valueIsBlank(String value) {
        return StringUtil.isBlank(value);
    }

    /**
     * 获取模式Options
     *
     * @param flags 参数
     * @return 结果字符串
     */
    private static String patternOptions(int flags) {
        StringBuilder options = new StringBuilder();
        if ((flags & Pattern.CASE_INSENSITIVE) != 0) {
            options.append("i");
        }
        if ((flags & Pattern.MULTILINE) != 0) {
            options.append("m");
        }
        if ((flags & Pattern.DOTALL) != 0) {
            options.append("s");
        }
        if ((flags & Pattern.COMMENTS) != 0) {
            options.append("x");
        }
        return options.toString();
    }

    /**
     * 构建记录数据
     *
     * @param column  字段
     * @param value   值
     * @param builder 缓存
     * @param deep    深度
     */
    private static void buildRecordData(MongoColumn column, Object value, StringBuilder builder, int deep) {
        builder.append(",\n");
        builder.repeat("\t", deep);
        String type = value == null ? column.getType() : ShellMongoUtil.getType(value);
        builder.append(column.getName())
                .append(": ")
                .append(buildRecordValue(value, type, deep));
    }

    /**
     * 构建记录数据
     *
     * @param colName 字段名
     * @param value   值
     * @param builder 缓存
     * @param deep    深度
     */
    private static void buildRecordData(String colName, Object value, StringBuilder builder, int deep) {
        builder.append(",\n");
        builder.repeat("\t", deep);
        builder.append(colName)
                .append(": ")
                .append(buildRecordValue(value, deep));
    }

    /**
     * 转换为插入脚本
     *
     * @param record 记录
     * @return 结果
     */
    public static String toInsertScript(MongoRecord record) {
        MongoColumn column = record.getColumns().getFirst();
        String script = getRecordScript(record, false);
        return toInsertScript(column.getTableName(), script);
    }

    /**
     * 转换为插入脚本
     *
     * @param collectionName 记录
     * @param doc            文档
     * @return 结果
     */
    public static String toInsertScript(String collectionName, String doc) {
        if (collectionName == null) {
            return doc;
        }
        String sql = """
                db.getCollection('$collection').insert($doc);
                """;
        return sql.replace("$collection", collectionName).replace("$doc", doc);
    }

    /**
     * 转换为插入脚本
     *
     * @param records 记录列表
     * @return 结果
     */
    public static List<String> toInsertScript(List<MongoRecord> records) {
        List<String> list = new ArrayList<>();
        for (MongoRecord record : records) {
            list.add(toInsertScript(record));
        }
        return list;
    }

    /**
     * 转换为更新脚本
     *
     * @param record 记录
     * @return 结果
     */
    public static String toUpdateScript(MongoRecord record) {
        MongoColumn column = record._idColumn();
        Object id = record._idValue();
        String script = getRecordScript(record, true);
        return toUpdateScript(column.getTableName(), id, script);
    }

    /**
     * 转换为更新脚本
     *
     * @param collectionName 记录
     * @param id             id
     * @param doc            文档
     * @return 结果
     */
    public static String toUpdateScript(String collectionName, Object id, String doc) {
        String sql = """
                db.getCollection('$collection').update({_id: $id},{$set: $doc});
                """;
        Object idVal = buildRecordValue(id, 0);
        return sql.replace("$collection", collectionName).replace("$id", idVal.toString()).replace("$doc", doc);
    }

    /**
     * 转换为替换脚本
     *
     * @param function 记录
     * @return 结果
     */
    public static String toReplaceScript(MongoFunction function) {
        String script = """
                db.getCollection('$collectionName').replaceOne(
                    { _id: $id },
                    { _id: $name, value: Code('$code') },
                    { upsert: true }
                );
                """;
        String id = buildRecordValue(function.getName(), 0).toString();
        script = script.replace("$collectionName", ShellMongoUtil.SYSTEM_JS);
        script = script.replace("$id", id);
        script = script.replace("$name", id);
        script = script.replace("$code", escapeScriptString(function.getCode()));
        return script;
    }

    /**
     * 值规整化
     *
     * @param value 值
     * @return 规整后的值
     */
    public static Object valueStandardization(Object value) {
        if (value instanceof Binary clob) {
            return clob.getData();
        }
        if (value instanceof Code clob) {
            return clob.getCode();
        }
        return value;
    }
}
