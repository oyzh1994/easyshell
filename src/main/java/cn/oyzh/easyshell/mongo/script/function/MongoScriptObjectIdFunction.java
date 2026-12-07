package cn.oyzh.easyshell.mongo.script.function;

import cn.oyzh.common.util.ArrayUtil;
import org.bson.types.ObjectId;
import org.openjdk.nashorn.api.scripting.AbstractJSObject;
import org.openjdk.nashorn.internal.runtime.Undefined;

/**
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class MongoScriptObjectIdFunction extends AbstractJSObject {

    @Override
    public boolean isFunction() {
        return true;
    }

    @Override
    public Object call(Object obj, Object... args) {
        if (args == null
                || ArrayUtil.isEmpty(args)
                || args[0] == null
                || args[0] instanceof Undefined) {
            return new ObjectId();
        }
        if (args[0] instanceof CharSequence sequence) {
            return new ObjectId(sequence.toString());
        }
        return new ObjectId();
    }
}