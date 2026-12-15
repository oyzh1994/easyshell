package cn.oyzh.easyshell.mongo.script;

import cn.oyzh.common.util.ReflectUtil;
import cn.oyzh.easyshell.util.mongo.ShellMongoDataUtil;
import org.bson.Document;
import org.openjdk.nashorn.api.scripting.ScriptObjectMirror;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author oyzh
 * @since 2026-06-29
 */
public class MongoScriptUtil {
    /**
     * 私有构造，禁止实例化
     */
    private MongoScriptUtil() {
    }

    /**
     * 获取数据库Funcions
     *
     * @return 结果字符串
     */
    public static Set<String> databaseFuncions() {
        return functions(MongoScriptDatabase.class);
    }

    /**
     * 获取collectionFuncions
     *
     * @return 结果字符串
     */
    public static Set<String> collectionFuncions() {
        return functions(MongoScriptCollection.class);
    }

    /**
     * 获取functions
     *
     * @param clazz 参数
     * @return 结果字符串
     */
    public static Set<String> functions(Class<?> clazz) {
        // TODO(reflect): 脚本补全需要把 MongoScriptDatabase/MongoScriptCollection 的公开 API 整体暴露，
        //     维护列表会与实现漂移，因此按运行时 Class 枚举公开方法；仅读取方法名用于补全。
        Set<String> functions = new HashSet<>();
        Method[] methods = clazz.getMethods();
        for (Method method : methods) {
            if (Modifier.isStatic(method.getModifiers())
                    || Modifier.isNative(method.getModifiers())
                    || Modifier.isProtected(method.getModifiers())
                    || Modifier.isPrivate(method.getModifiers())
            ) {
                continue;
            }
            String mName = method.getName();
            if (ReflectUtil.objectMethodNames().contains(mName)) {
                continue;
            }
            functions.add(mName);
        }
        return functions;
    }

    // === 公开 API ===

    /**
     * 转换为文档列表
     *
     * @param obj 对象
     * @return 结果集合
     */
    public static List<Document> toDocumentList(Object obj) {
        List<Document> list = new ArrayList<>();
        Collection<?> values;
        if (obj instanceof ScriptObjectMirror mirror) {
            values = mirror.values();
        } else if (obj instanceof Collection<?> c) {
            values = c;
        } else {
            return list;
        }
        for (Object o : values) {
            Document doc = toDocument(o);
            if (doc != null) {
                list.add(doc);
            }
        }
        return list;
    }

    /**
     * obj → Document。ScriptObjectMirror 数组返回 null。
     *
     * @param obj 对象
     */
    public static Document toDocument(Object obj) {
        if (obj instanceof ScriptObjectMirror mirror) {
            return mirror.isArray() ? null : toDocument(mirror);
        }
        if (obj instanceof Map map) {
            return toDocument((Map<String, Object>) map);
        }
        return null;
    }

    /**
     * obj → Document，非 Map 时返回空 Document（filter 默认值场景）
     *
     * @param obj 对象
     */
    public static Document toDocumentOrDefault(Object obj) {
        Document doc = toDocument(obj);
        return doc != null ? doc : new Document();
    }

    /**
     * 递归转换：ScriptObjectMirror 数组→List，对象→Document，Collection→List
     *
     * @param value 值
     */
    public static Object convertValue(Object value) {
        if (value instanceof ScriptObjectMirror mirror) {
            if (mirror.isArray()) {
                List<Object> list = new ArrayList<>();
                for (Object item : mirror.values()) {
                    list.add(convertValue(item));
                }
                return list;
            }
            if ("RegExp".equals(mirror.getClassName())) {
                Object defaultValue = mirror.getDefaultValue(null);
                return ShellMongoDataUtil.parseRegex(
                        defaultValue == null ? "" : defaultValue.toString());
            }
            if ("Date".equals(mirror.getClassName())) {
                Object timeValue = mirror.callMember("getTime");
                if (timeValue instanceof Number number) {
                    return new Date(number.longValue());
                }
            }
            return toDocument(mirror);
        }
        if (value instanceof Map map) {
            return toDocument(map);
        }
        if (value instanceof Collection collection) {
            List<Object> list = new ArrayList<>();
            for (Object item : collection) {
                list.add(convertValue(item));
            }
            return list;
        }
        return value;
    }

    /**
     * Map → Document，递归转换所有 value
     *
     * @param map 映射
     */
    public static Document toDocument(Map<String, Object> map) {
        Document doc = new Document();
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            doc.put(entry.getKey(), convertValue(entry.getValue()));
        }
        return doc;
    }
}
