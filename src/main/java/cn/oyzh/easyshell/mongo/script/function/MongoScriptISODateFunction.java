package cn.oyzh.easyshell.mongo.script.function;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.ArrayUtil;
import cn.oyzh.easyshell.util.mongo.ShellMongoUtil;
import org.openjdk.nashorn.api.scripting.AbstractJSObject;
import org.openjdk.nashorn.internal.runtime.Undefined;

import java.util.Date;

/**
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class MongoScriptISODateFunction extends AbstractJSObject {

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
            return new Date();
        }
        if (!args[0].toString().isEmpty()) {
            try {
                return ShellMongoUtil.parseDate(args[0].toString());
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
        return new Date();
    }
}