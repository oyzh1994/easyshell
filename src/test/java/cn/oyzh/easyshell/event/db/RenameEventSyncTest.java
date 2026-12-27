package cn.oyzh.easyshell.event.db;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 对象重命名事件必须同步派发。
 * <p>
 * 树节点发完事件后会把对象名改成新名，而设计页持有同一对象、tab 按旧名定位；
 * 异步派发会让订阅执行时对象已是新名，导致重命名后关不掉既有 tab。
 * </p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class RenameEventSyncTest {

    @Test
    public void objectRenameEventsUseSyncDispatch() throws IOException {
        Map<String, String> methods = new LinkedHashMap<>();
        methods.put("src/main/java/cn/oyzh/easyshell/event/db/table/ShellDBTableEventUtil.java", "tableRenamed");
        methods.put("src/main/java/cn/oyzh/easyshell/event/db/view/ShellDBViewEventUtil.java", "viewRenamed");
        methods.put("src/main/java/cn/oyzh/easyshell/event/db/function/ShellDBFunctionEventUtil.java", "functionRenamed");
        methods.put("src/main/java/cn/oyzh/easyshell/event/db/procedure/ShellDBProcedureEventUtil.java", "procedureRenamed");
        methods.put("src/main/java/cn/oyzh/easyshell/event/db/sequence/ShellDBSequenceEventUtil.java", "sequenceRenamed");
        methods.put("src/main/java/cn/oyzh/easyshell/event/db/event/ShellDBEventEventUtil.java", "eventRenamed");
        methods.put("src/main/java/cn/oyzh/easyshell/event/db/index/ShellDBIndexEventUtil.java", "renameIndex");
        methods.put("src/main/java/cn/oyzh/easyshell/event/db/trigger/ShellDBTriggerEventUtil.java", "renameTrigger");
        methods.put("src/main/java/cn/oyzh/easyshell/event/db/type/ShellDBTypeEventUtil.java", "renameType");

        for (Map.Entry<String, String> entry : methods.entrySet()) {
            Path source = Paths.get(entry.getKey());
            String body = methodBody(source, entry.getValue());
            assertTrue(source + " / " + entry.getValue() + " 未找到方法体", body != null && !body.isEmpty());
            assertTrue(source + " / " + entry.getValue() + " 应使用同步派发",
                    body.contains("EventUtil.postSync(event)"));
            assertFalse(source + " / " + entry.getValue() + " 不可使用异步派发",
                    body.contains("EventUtil.post(event)"));
        }
    }

    private static String methodBody(Path source, String methodName) throws IOException {
        String text = new String(Files.readAllBytes(source), StandardCharsets.UTF_8);
        Matcher matcher = Pattern.compile("public static void " + methodName + "\\s*\\([\\s\\S]*?\\n    \\}")
                .matcher(text);
        return matcher.find() ? matcher.group() : null;
    }
}
