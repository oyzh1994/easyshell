package cn.oyzh.easyshell.mongo.script.function;

import cn.oyzh.common.util.ArrayUtil;
import cn.oyzh.common.util.Base64Util;
import org.bson.types.Binary;
import org.openjdk.nashorn.api.scripting.AbstractJSObject;
import org.openjdk.nashorn.internal.runtime.Undefined;

/**
 * mongosh 的 BinData(subtype, base64) 构造函数
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class MongoScriptBinDataFunction extends AbstractJSObject {

    @Override
    public boolean isFunction() {
        return true;
    }

    @Override
    public Object call(Object obj, Object... args) {
        if (args == null || ArrayUtil.isEmpty(args)
                || args[0] == null || args[0] instanceof Undefined) {
            return new Binary((byte) 0, new byte[0]);
        }
        int type = args[0] instanceof Number number
                ? number.intValue() : Integer.parseInt(args[0].toString());
        String base64 = args.length > 1 && args[1] != null && !(args[1] instanceof Undefined)
                ? args[1].toString() : "";
        return new Binary((byte) type, Base64Util.decode(base64));
    }
}
