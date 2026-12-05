package cn.oyzh.easyshell.mongo.script.function;

import cn.oyzh.common.util.Base64Util;
import org.bson.types.Binary;

/**
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class MongoScriptBinaryFunction {

    /**
     * 从Base64创建
     *
     * @return 处理结果
     */
    public Binary createFromBase64() {
        return this.createFromBase64("", 0);
    }

    /**
     * 从Base64创建
     *
     * @param base64 参数
     * @param type 类型
     * @return 处理结果
     */
    public Binary createFromBase64(String base64, int type) {
        byte[] data = Base64Util.decode(base64);
        return new Binary((byte) type, data);
    }
}
