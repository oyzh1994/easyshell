package cn.oyzh.easyshell.db2;

import cn.oyzh.easyshell.db2.ShellDb2Helper;
import cn.oyzh.easyshell.db2.object.Db2RoutineParam;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * DB2 例程参数定义测试：函数支持 IN/OUT/INOUT、类型长度、编译型函数体。
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class Db2FunctionParamDefinitionTest {

    @BeforeClass
    public static void initFields() {
        ShellDb2ColumnUtil.init();
    }

    @Test
    public void functionParamSupportsInOutAndInOut() {
        Db2RoutineParam param = new Db2RoutineParam();
        param.setName("a");
        param.setType("INTEGER");
        param.setMode("OUT");
        // DB2 编译型 SQL 标量函数支持 OUT/INOUT，标记为函数参数后不应被强制回 IN
        param.setFunctionParam(true);
        assertTrue(param.isFunctionParam());
        assertEquals("OUT", param.getMode());
        assertEquals("OUT \"a\" INTEGER", param.getDefinition());

        Db2RoutineParam inout = new Db2RoutineParam();
        inout.setName("b");
        inout.setType("INTEGER");
        inout.setMode("IN/OUT");
        inout.setFunctionParam(true);
        assertEquals("INOUT \"b\" INTEGER", inout.getDefinition());

        // 默认 IN 模式的函数参数仍省略模式前缀（DB2 默认 IN）
        Db2RoutineParam in = new Db2RoutineParam();
        in.setName("c");
        in.setType("INTEGER");
        in.setMode("IN");
        in.setFunctionParam(true);
        assertEquals("IN", in.getMode());
        assertEquals("\"c\" INTEGER", in.getDefinition());
    }

    @Test
    public void outputFunctionUsesCompiledBodyWithoutAtomic() {
        String outParams = "OUT \"P_OUT\" INTEGER";
        String ddl = ShellDb2Helper.buildRoutineDdl("FUNCTION", "DEMO", "F_OUT", outParams,
                "INTEGER", null, "BEGIN SET P_OUT = 1; RETURN 2; END");
        // 含 OUT/INOUT 的 DB2 SQL 标量函数必须使用 BEGIN...END，BEGIN ATOMIC 会被拒绝
        assertTrue(ddl, ddl.contains("BEGIN SET P_OUT = 1; RETURN 2; END"));
        assertFalse(ddl, ddl.contains("BEGIN ATOMIC"));

        String normalDdl = ShellDb2Helper.buildRoutineDdl("FUNCTION", "DEMO", "F_IN", "\"P\" INTEGER",
                "INTEGER", null, "RETURN P + 1");
        assertTrue(normalDdl, normalDdl.contains("BEGIN ATOMIC"));

        Map<Integer, String> modes = ShellDb2Helper.parseRoutineParamModes(
                "CREATE OR REPLACE FUNCTION DEMO.F_MIX(IN P_IN INTEGER, OUT P_OUT INTEGER, "
                        + "INOUT P_IO INTEGER, P_DEFAULT INTEGER) RETURNS INTEGER LANGUAGE SQL BEGIN RETURN 1; END");
        assertEquals("IN", modes.get(1));
        assertEquals("OUT", modes.get(2));
        assertEquals("IN/OUT", modes.get(3));
        assertEquals("IN", modes.get(4));
    }

    @Test
    public void procedureInOutUsesDb2Keyword() {
        Db2RoutineParam param = new Db2RoutineParam();
        param.setName("c");
        param.setType("VARCHAR");
        param.setSize(64);
        param.setMode("IN/OUT");
        assertFalse(param.isFunctionParam());
        assertEquals("INOUT \"c\" VARCHAR(64)", param.getDefinition());
    }

    @Test
    public void typeDefinitionIncludesSizeAndDigits() {
        Db2RoutineParam param = new Db2RoutineParam();
        param.setType("DECIMAL");
        param.setSize(10);
        param.setDigits(2);
        assertEquals("DECIMAL(10,2)", param.getTypeDefinition());
    }

    @Test
    public void varcharWithoutSizeUsesDefaultLength() {
        Db2RoutineParam param = new Db2RoutineParam();
        param.setName("c");
        param.setType("VARCHAR");
        param.setFunctionParam(true);
        // 未填长度时补默认长度，避免生成裸 VARCHAR（DB2 SQLCODE=-604）
        assertEquals("VARCHAR(255)", param.getTypeDefinition());
        assertEquals("\"c\" VARCHAR(255)", param.getDefinition());
    }

    @Test
    public void integerTypeNeverEmitsLength() {
        // DB2 回读会把整数类型的字节长度填进 size（INTEGER->4/SMALLINT->2/BIGINT->8），
        // 但整数类型不接受长度参数，补成 INTEGER(4) 会报 SQLCODE=-104 / 42601
        Db2RoutineParam param = new Db2RoutineParam();
        param.setName("a");
        param.setType("INTEGER");
        param.setFunctionParam(true);
        param.setSize(4);
        assertEquals("INTEGER", param.getTypeDefinition());
        assertEquals("\"a\" INTEGER", param.getDefinition());
        for (String type : new String[]{"SMALLINT", "BIGINT"}) {
            Db2RoutineParam p = new Db2RoutineParam();
            p.setType(type);
            p.setSize(8);
            assertEquals(type, p.getTypeDefinition());
        }
    }
}
