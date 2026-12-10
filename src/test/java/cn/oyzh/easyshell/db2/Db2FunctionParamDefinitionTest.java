package cn.oyzh.easyshell.db2;

import cn.oyzh.easyshell.db2.object.Db2RoutineParam;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * DB2 例程参数定义测试：函数只支持 IN、INOUT 写法、类型长度。
 */
public class Db2FunctionParamDefinitionTest {

    @BeforeClass
    public static void initFields() {
        ShellDb2ColumnUtil.init();
    }

    @Test
    public void functionParamForcesInAndOmitsMode() {
        Db2RoutineParam param = new Db2RoutineParam();
        param.setName("a");
        param.setType("INTEGER");
        param.setMode("OUT");
        // 标记为函数参数后，模式强制回 IN
        param.setFunctionParam(true);
        assertTrue(param.isFunctionParam());
        assertEquals("IN", param.getMode());
        // 函数参数定义不带模式前缀（DB2 SQL 函数默认 IN）
        assertEquals("\"a\" INTEGER", param.getDefinition());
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
