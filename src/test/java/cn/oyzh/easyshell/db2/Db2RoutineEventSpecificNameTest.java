package cn.oyzh.easyshell.db2;

import cn.oyzh.easyshell.db2.object.Db2Function;
import cn.oyzh.easyshell.db2.object.Db2Procedure;
import cn.oyzh.easyshell.event.db.function.ShellDBFunctionDesignEvent;
import cn.oyzh.easyshell.event.db.function.ShellDBFunctionRenamedEvent;
import cn.oyzh.easyshell.event.db.procedure.ShellDBProcedureDesignEvent;
import cn.oyzh.easyshell.event.db.procedure.ShellDBProcedureRenamedEvent;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * DB2 例程事件携带 SPECIFICNAME 的测试。
 * <p>
 * Tab 收敛按 name + specificName 定位，事件必须能稳定读出 specificName。
 * </p>
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class Db2RoutineEventSpecificNameTest {

    @Test
    public void functionDesignEventReadsSpecificName() {
        Db2Function function = new Db2Function();
        function.setName("func1");
        function.setSpecificName("SQL261210092908720");
        ShellDBFunctionDesignEvent event = new ShellDBFunctionDesignEvent();
        event.data(function);
        assertEquals("func1", event.functionName());
        assertEquals("SQL261210092908720", event.specificName());
    }

    @Test
    public void functionDesignEventWithoutSpecificName() {
        ShellDBFunctionDesignEvent event = new ShellDBFunctionDesignEvent();
        event.data(new Db2Function());
        assertNull(event.specificName());
    }

    @Test
    public void procedureDesignEventReadsSpecificName() {
        Db2Procedure procedure = new Db2Procedure();
        procedure.setName("proc1");
        procedure.setSpecificName("SPEC1");
        ShellDBProcedureDesignEvent event = new ShellDBProcedureDesignEvent();
        event.data(procedure);
        assertEquals("proc1", event.procedureName());
        assertEquals("SPEC1", event.specificName());
    }

    @Test
    public void renamedEventsCarrySpecificName() {
        ShellDBFunctionRenamedEvent functionEvent = new ShellDBFunctionRenamedEvent();
        functionEvent.data("oldFunc");
        functionEvent.setNewFunctionName("newFunc");
        functionEvent.setSpecificName("FSPEC");
        assertEquals("oldFunc", functionEvent.functionName());
        assertEquals("newFunc", functionEvent.getNewFunctionName());
        assertEquals("FSPEC", functionEvent.getSpecificName());

        ShellDBProcedureRenamedEvent procedureEvent = new ShellDBProcedureRenamedEvent();
        procedureEvent.data("oldProc");
        procedureEvent.setNewProcedureName("newProc");
        procedureEvent.setSpecificName("PSPEC");
        assertEquals("oldProc", procedureEvent.procedureName());
        assertEquals("newProc", procedureEvent.getNewProcedureName());
        assertEquals("PSPEC", procedureEvent.getSpecificName());
    }
}
