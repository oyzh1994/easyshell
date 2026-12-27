package cn.oyzh.easyshell.postgresql;

import cn.oyzh.easyshell.dameng.object.DamengRoutineParam;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRoutineParam;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * RoutineParamModeStatusTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-12
 */
public class RoutineParamModeStatusTest {

    /**
     * 执行postgresql模式ChangeMarks参数Changed处理
     */
    @Test
    public void postgresqlModeChangeMarksParamChanged() {
        PostgresqlRoutineParam param = new PostgresqlRoutineParam();
        param.setMode("IN");
        assertFalse(param.isChanged());

        param.setMode("OUT");
        assertTrue(param.isChanged());
    }

    /**
     * 执行dameng模式ChangeMarks参数Changed处理
     */
    @Test
    public void damengModeChangeMarksParamChanged() {
        DamengRoutineParam param = new DamengRoutineParam();
        param.setMode("IN");
        assertFalse(param.isChanged());

        param.setMode("OUT");
        assertTrue(param.isChanged());
    }
}
