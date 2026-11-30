package cn.oyzh.easyshell.test.mongo;

import cn.oyzh.easyshell.util.mongo.ShellMongoDataUtil;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * Mongo JavaScript 字面量测试。
 */
public class MongoScriptLiteralTest {

    @Test
    public void escapesMultilineCodeForScriptLiteral() {
        String script = ShellMongoDataUtil.toCodeScript(
                "function func(){\n    return 'value';\n}");

        assertEquals("Code('function func(){\\n    return \\'value\\';\\n}')", script);
    }

    @Test
    public void escapesJavaScriptLineSeparators() {
        String script = ShellMongoDataUtil.toCodeScript("function func(){\u2028}");

        assertEquals("Code('function func(){\\u2028}')", script);
    }
}
