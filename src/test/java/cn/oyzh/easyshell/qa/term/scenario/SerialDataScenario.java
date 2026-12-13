package cn.oyzh.easyshell.qa.term.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.term.TermAssert;
import cn.oyzh.easyshell.qa.term.TermDriver;
import cn.oyzh.easyshell.qa.term.TermScenario;
import cn.oyzh.easyshell.serial.ShellSerialClient;
import cn.oyzh.easyshell.serial.ShellSerialDataListener;
import cn.oyzh.easyshell.serial.ShellSerialTtyConnector;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.Queue;

/**
 * 串口专有场景：数据队列与连接器读取。
 *
 * <p>串口的字节到达后由 {@code ShellSerialDataListener} 缓存在字符队列，
 * 连接器按字符取出。通过反射注入队列验证 FIFO 与空队列填充行为，
 * 不依赖真实串口硬件。其他协议记 SKIP。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class SerialDataScenario implements TermScenario {

    private static final String NAME = "serial-data";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(TermDriver driver, CoverageMatrix matrix) {
        if (!driver.supportsSerialData()) {
            TermAssert.skip(driver, matrix, NAME, "serial-data", "协议没有串口数据队列");
            return;
        }
        TermAssert.check(driver, matrix, NAME, "data-queue", () -> {
            ShellSerialDataListener listener = new ShellSerialDataListener(StandardCharsets.UTF_8);
            TermAssert.isTrue(listener.isEmpty(), "初始队列应为空");
            TermAssert.equals(com.fazecast.jSerialComm.SerialPort.LISTENING_EVENT_DATA_AVAILABLE,
                    listener.getListeningEvents(), "监听事件类型错误");
            Queue<Character> queue = this.queue(listener);
            queue.add('a');
            queue.add('b');
            TermAssert.isTrue(!listener.isEmpty(), "写入后队列不应为空");
            TermAssert.equals(Character.valueOf('a'), listener.takeChar(), "首个字符错误");
            TermAssert.equals(Character.valueOf('b'), listener.takeChar(), "第二个字符错误");
            TermAssert.isTrue(listener.isEmpty(), "取完后队列应为空");
            TermAssert.equals(null, listener.takeChar(), "空队列取字符应为 null");
        });

        TermAssert.check(driver, matrix, NAME, "connector-read", () -> {
            ShellSerialClient client = (ShellSerialClient) driver.newClient();
            ShellSerialTtyConnector connector = new ShellSerialTtyConnector(client);
            ShellSerialDataListener listener = new ShellSerialDataListener(StandardCharsets.UTF_8);
            this.queue(listener).add('H');
            this.queue(listener).add('i');
            Field listenerField = ShellSerialTtyConnector.class.getDeclaredField("listener");
            listenerField.setAccessible(true);
            listenerField.set(connector, listener);

            char[] buffer = new char[4];
            int length = connector.read(buffer, 0, buffer.length);
            TermAssert.equals(2, length, "读取字符数错误");
            TermAssert.equals('H', buffer[0], "首字符错误");
            TermAssert.equals('i', buffer[1], "次字符错误");
            TermAssert.equals((char) 0, buffer[2], "剩余缓冲应填 0");
        });
    }

    /**
     * 取出监听器内部的字符队列（包外测试用反射）。
     *
     * @param listener 监听器
     * @return 字符队列
     * @throws Exception 反射异常
     */
    @SuppressWarnings("unchecked")
    private Queue<Character> queue(ShellSerialDataListener listener) throws Exception {
        Field field = ShellSerialDataListener.class.getDeclaredField("characters");
        field.setAccessible(true);
        return (Queue<Character>) field.get(listener);
    }
}
