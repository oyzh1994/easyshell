package cn.oyzh.easyshell.terminal;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 命令并行广播器测试。
 *
 * @author oyzh
 * @since 2026-12-21
 */
public class ShellParallelCommandHubTest {

    /**
     * 直接执行器，测试中同步执行广播
     */
    private static final Executor DIRECT_EXECUTOR = Runnable::run;

    /**
     * 未开启时不广播，开关切换时通知监听器
     */
    @Test
    public void disabledDoesNotBroadcastAndStateListenersAreNotified() {
        ShellParallelCommandHub hub = new ShellParallelCommandHub(DIRECT_EXECUTOR);
        List<String> sourceLog = new ArrayList<>();
        List<String> targetLog = new ArrayList<>();
        List<Boolean> states = new ArrayList<>();
        hub.addStateListener(states::add);
        hub.register(new RecordingTarget("source", sourceLog));
        hub.register(new RecordingTarget("target", targetLog));

        hub.broadcastString("source", "ls");
        hub.broadcastBytes("source", new byte[]{'l', 's'});
        assertTrue(sourceLog.isEmpty());
        assertTrue(targetLog.isEmpty());
        assertFalse(hub.isEnabled());
        assertTrue(states.isEmpty());

        assertTrue(hub.toggle());
        assertTrue(hub.isEnabled());
        assertEquals(List.of(true), states);

        hub.setEnabled(false);
        assertFalse(hub.isEnabled());
        assertEquals(List.of(true, false), states);
    }

    /**
     * 开启后广播到除来源外的全部目标
     */
    @Test
    public void broadcastStringAndBytesToAllOtherTargets() {
        ShellParallelCommandHub hub = new ShellParallelCommandHub(DIRECT_EXECUTOR);
        List<String> sourceLog = new ArrayList<>();
        List<String> secondLog = new ArrayList<>();
        List<String> thirdLog = new ArrayList<>();
        hub.register(new RecordingTarget("source", sourceLog));
        hub.register(new RecordingTarget("second", secondLog));
        hub.register(new RecordingTarget("third", thirdLog));
        hub.setEnabled(true);

        hub.broadcastString("source", "echo hi\r");
        assertEquals(List.of("string:echo hi\r"), secondLog);
        assertEquals(List.of("string:echo hi\r"), thirdLog);
        assertTrue("来源终端不应被重复写入", sourceLog.isEmpty());

        hub.broadcastBytes("source", new byte[]{0x03});
        assertEquals(List.of("string:echo hi\r", "bytes:[3]"), secondLog);
        assertEquals(List.of("string:echo hi\r", "bytes:[3]"), thirdLog);
    }

    /**
     * 忽略空输入、来源除外、注销后的目标不再接收
     */
    @Test
    public void ignoresEmptyInputAndUnregisteredTargets() {
        ShellParallelCommandHub hub = new ShellParallelCommandHub(DIRECT_EXECUTOR);
        List<String> targetLog = new ArrayList<>();
        hub.register(new RecordingTarget("source", new ArrayList<>()));
        hub.register(new RecordingTarget("target", targetLog));
        hub.setEnabled(true);

        hub.broadcastString("source", null);
        hub.broadcastString("source", "");
        hub.broadcastBytes("source", null);
        hub.broadcastBytes("source", new byte[0]);
        assertTrue(targetLog.isEmpty());

        hub.unregister("target");
        assertEquals(1, hub.targetCount());
        hub.broadcastString("source", "pwd");
        assertTrue(targetLog.isEmpty());
    }

    /**
     * 单个目标写入失败不影响其他目标
     */
    @Test
    public void failingTargetDoesNotBlockOtherTargets() {
        ShellParallelCommandHub hub = new ShellParallelCommandHub(DIRECT_EXECUTOR);
        List<String> healthyLog = new ArrayList<>();
        hub.register(new RecordingTarget("source", new ArrayList<>()));
        hub.register(new ShellParallelCommandHub.Target() {
            @Override
            public Object id() {
                return "broken";
            }

            @Override
            public void writeBytes(byte[] bytes) {
                throw new IllegalStateException("write bytes failed");
            }

            @Override
            public void writeString(String text) {
                throw new IllegalStateException("write string failed");
            }
        });
        hub.register(new RecordingTarget("healthy", healthyLog));
        hub.setEnabled(true);

        hub.broadcastString("source", "whoami\r");
        assertEquals(List.of("string:whoami\r"), healthyLog);
        hub.broadcastBytes("source", new byte[]{0x0D});
        assertEquals(List.of("string:whoami\r", "bytes:[13]"), healthyLog);
    }

    /**
     * 广播任务执行前关闭开关时不再写入
     */
    @Test
    public void queuedBroadcastIsDroppedWhenDisabledBeforeExecution() {
        List<Runnable> queue = new ArrayList<>();
        ShellParallelCommandHub hub = new ShellParallelCommandHub(queue::add);
        List<String> targetLog = new ArrayList<>();
        hub.register(new RecordingTarget("source", new ArrayList<>()));
        hub.register(new RecordingTarget("target", targetLog));
        hub.setEnabled(true);

        hub.broadcastString("source", "ls");
        assertEquals(1, queue.size());
        hub.setEnabled(false);
        queue.forEach(Runnable::run);
        assertTrue(targetLog.isEmpty());
    }

    /**
     * 记录写入内容的测试目标
     */
    private static final class RecordingTarget implements ShellParallelCommandHub.Target {

        private final Object id;

        private final List<String> log;

        private RecordingTarget(Object id, List<String> log) {
            this.id = id;
            this.log = log;
        }

        @Override
        public Object id() {
            return this.id;
        }

        @Override
        public void writeBytes(byte[] bytes) {
            this.log.add("bytes:" + java.util.Arrays.toString(bytes));
        }

        @Override
        public void writeString(String text) {
            this.log.add("string:" + text);
        }
    }
}
