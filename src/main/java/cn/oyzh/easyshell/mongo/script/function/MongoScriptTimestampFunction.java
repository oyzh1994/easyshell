package cn.oyzh.easyshell.mongo.script.function;

import cn.oyzh.common.util.ArrayUtil;
import org.bson.BsonTimestamp;
import org.openjdk.nashorn.api.scripting.AbstractJSObject;
import org.openjdk.nashorn.internal.runtime.Undefined;

import java.util.Map;

/**
 * MongoDB Timestamp 构造函数
 *
 * @author oyzh
 * @since 2026-11-25
 */
public class MongoScriptTimestampFunction extends AbstractJSObject {

    @Override
    public boolean isFunction() {
        return true;
    }

    @Override
    public Object call(Object obj, Object... args) {
        if (args == null || ArrayUtil.isEmpty(args)
                || args[0] == null || args[0] instanceof Undefined) {
            return new BsonTimestamp();
        }
        // mongosh 支持 Timestamp({t: seconds, i: increment}) 对象形式
        if (args[0] instanceof Map map) {
            int seconds = toInt(map.get("t"));
            int increment = toInt(map.get("i"));
            return new BsonTimestamp(seconds, increment);
        }
        int seconds = args[0] instanceof Number number
                ? number.intValue() : Integer.parseInt(args[0].toString());
        int increment = args.length > 1 && args[1] instanceof Number number
                ? number.intValue() : 0;
        return new BsonTimestamp(seconds, increment);
    }

    private int toInt(Object value) {
        if (value == null || value instanceof Undefined) {
            return 0;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        return Integer.parseInt(value.toString());
    }
}
