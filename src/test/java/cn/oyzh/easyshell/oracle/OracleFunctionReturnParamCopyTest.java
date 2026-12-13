package cn.oyzh.easyshell.oracle;

import cn.oyzh.easyshell.oracle.object.OracleFunction;
import cn.oyzh.easyshell.oracle.object.OracleRoutineParam;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/**
 * Oracle 函数刷新列表时返回值保留回归。
 * <p>
 * 刷新函数列表走 {@code selectFunctionsSimple(full=false)}，源对象不带参数/返回值/定义
 * （{@code getParams()==null}）。树上节点通过 {@code ObjectCopier.copy()} 用该简单对象
 * 增量更新。若 copy 用 null 覆盖返回值，树上函数对象的 returnParam 被抹掉，
 * 导致克隆/信息/再次设计等复用该对象的场景返回值丢失（「刷新函数列表后返回值丢失」）。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class OracleFunctionReturnParamCopyTest {

    /**
     * 构造带返回值的 full 对象（模拟 full=true 查询：params 为非 null 列表）。
     */
    private static OracleFunction fullFunction(String name, String returnType) {
        OracleFunction function = new OracleFunction();
        function.setName(name);
        function.setSchema("DEMO");
        List<OracleRoutineParam> params = new ArrayList<>();
        function.setParams(params);
        OracleRoutineParam ret = new OracleRoutineParam();
        ret.setPosition(0);
        ret.setMode("OUT");
        ret.setType(returnType);
        function.setReturnParam(ret);
        function.setDefinition("BEGIN RETURN 1; END;");
        return function;
    }

    /**
     * 构造 simple 对象（模拟 full=false 查询：params==null，只有轻量字段）。
     */
    private static OracleFunction simpleFunction(String name, String characteristic) {
        OracleFunction function = new OracleFunction();
        function.setName(name);
        function.setSchema("DEMO");
        function.setDefinition("");
        function.setCharacteristic(characteristic);
        return function;
    }

    @Test
    public void fullCopyStillCarriesReturnParam() {
        OracleFunction target = new OracleFunction();
        target.copy(fullFunction("F1", "NUMBER"));
        assertNotNull("full copy 必须带回返回值", target.getReturnParam());
        assertEquals("NUMBER", target.getReturnType());
    }

    @Test
    public void simpleRefreshKeepsReturnParam() {
        // 树上节点此前由 full 对象填充，带返回值
        OracleFunction node = new OracleFunction();
        node.copy(fullFunction("F1", "VARCHAR2"));
        assertEquals("VARCHAR2", node.getReturnType());

        // 刷新函数列表：用 simple 对象增量更新（full=false，无返回值信息）
        node.copy(simpleFunction("F1", "DETERMINISTIC"));

        // 修复点：simple 源未提供参数/返回值，不能抹掉节点已有的返回值
        assertNotNull("刷新函数列表不能清空已加载的返回值", node.getReturnParam());
        assertEquals("VARCHAR2", node.getReturnType());
        // 轻量字段仍按 simple 源覆盖
        assertEquals("DETERMINISTIC", node.getCharacteristic());
    }

    @Test
    public void fullCopyWithNullReturnCanClear() {
        // full 源（params 非 null）即使返回值为空，也代表服务端真实状态，必须覆盖清空
        OracleFunction node = new OracleFunction();
        node.copy(fullFunction("F1", "NUMBER"));
        OracleFunction fullWithoutReturn = new OracleFunction();
        fullWithoutReturn.setName("F1");
        fullWithoutReturn.setParams(new ArrayList<>());
        fullWithoutReturn.setReturnParam(null);
        fullWithoutReturn.setDefinition("BEGIN NULL; END;");
        node.copy(fullWithoutReturn);
        assertNull("full 源明确无返回值时应覆盖清空", node.getReturnParam());
    }
}
