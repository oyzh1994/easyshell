package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.object.DamengFunction;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import org.junit.Test;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * 达梦函数返回值必填校验回归测试。
 *
 * <p>用户日志：新建函数未填返回值时生成 {@code RETURN null}，达梦报「null 附近语法分析出错」。
 * 与 Oracle/DB2 一致，保存入口应先抛业务异常，而不是把 null 拼进 SQL。</p>
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class DamengFunctionReturnTypeValidationTest {

    @Test
    public void createFunctionRejectsBlankReturnType() {
        DBFunctionCreateParam<DamengFunction> param = new DBFunctionCreateParam<>(null, "DEMO");
        param.setSchema("DEMO");
        param.setFunction(function());

        try {
            client().createFunction(param);
            fail("返回值未填写时应抛出异常");
        } catch (ShellException ex) {
            assertTrue(ex.getMessage(), ex.getMessage().contains("return type is required"));
        }
    }

    @Test
    public void alertFunctionRejectsMissingFunction() {
        DBFunctionAlertParam<DamengFunction> param = new DBFunctionAlertParam<>(null, "DEMO");
        param.setSchema("DEMO");

        try {
            client().alertFunction(param);
            fail("函数对象缺失时应抛出异常");
        } catch (ShellException ex) {
            assertTrue(ex.getMessage(), ex.getMessage().contains("return type is required"));
        }
    }

    private static DamengFunction function() {
        DamengFunction function = new DamengFunction();
        function.setSchema("DEMO");
        function.setName("FN_NO_RETURN");
        function.setDefinition("BEGIN\n    RETURN 0;\nEND;");
        return function;
    }

    private static ShellDamengClient client() {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.DAMENG);
        connect.setHost("127.0.0.1:1");
        connect.setUser("unused");
        connect.setPassword("unused");
        return new ShellDamengClient(connect);
    }
}
