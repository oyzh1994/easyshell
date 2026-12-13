package cn.oyzh.easyshell.qa.term.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.term.TermAssert;
import cn.oyzh.easyshell.qa.term.TermDriver;
import cn.oyzh.easyshell.qa.term.TermScenario;

import java.io.ByteArrayInputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;

/**
 * Rsh 专有场景：伪终端包装命令与握手探测。
 *
 * <p>rsh 通过远端 python/script 包装器分配伪终端， handshake 由
 * {@code RshPtyInputStream} 过滤。相关类为包级可见，测试用反射驱动，
 * 其余协议记 SKIP。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class RshPtyScenario implements TermScenario {

    private static final String NAME = "rsh-pty";

    private static final String SUPPORT = "cn.oyzh.easyshell.rsh.RshPtySupport";

    private static final String STREAM = "cn.oyzh.easyshell.rsh.RshPtyInputStream";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(TermDriver driver, CoverageMatrix matrix) {
        if (!driver.supportsRshPty()) {
            TermAssert.skip(driver, matrix, NAME, "rsh-pty", "协议不分配远端伪终端");
            return;
        }
        TermAssert.check(driver, matrix, NAME, "pty-command", () -> {
            Class<?> support = Class.forName(SUPPORT);
            Method buildCommand = support.getDeclaredMethod("buildCommand", String.class);
            buildCommand.setAccessible(true);
            String command = (String) buildCommand.invoke(null, "xterm-256color");
            TermAssert.isTrue(command.contains("TERM='xterm-256color'"), "TERM 未写入命令: " + command);
            TermAssert.isTrue(command.contains("python3"), "python3 pty 分支缺失: " + command);
            TermAssert.isTrue(command.contains("script"), "script 回退分支缺失: " + command);
            TermAssert.isTrue(command.contains("${SHELL:-/bin/sh}"), "shell 兜底缺失: " + command);

            Method resize = support.getDeclaredMethod("resizeSequence", int.class, int.class);
            resize.setAccessible(true);
            TermAssert.equals("\u0000\u0000RSZ;24;80\u0000", resize.invoke(null, 24, 80),
                    "尺寸调整序列错误");

            Field prefixField = support.getDeclaredField("PTY_HANDSHAKE_PREFIX");
            prefixField.setAccessible(true);
            TermAssert.equals("\u001B]9999;rshpty;", prefixField.get(null), "握手前缀错误");
        });

        TermAssert.check(driver, matrix, NAME, "pty-handshake", () -> {
            Class<?> support = Class.forName(SUPPORT);
            Field prefixField = support.getDeclaredField("PTY_HANDSHAKE_PREFIX");
            prefixField.setAccessible(true);
            String prefix = (String) prefixField.get(null);

            Class<?> streamClass = Class.forName(STREAM);
            Constructor<?> ctor = streamClass.getDeclaredConstructor(java.io.InputStream.class);
            ctor.setAccessible(true);
            Method probe = streamClass.getDeclaredMethod("probe");
            probe.setAccessible(true);
            Method supported = streamClass.getDeclaredMethod("isResizeSupported");
            supported.setAccessible(true);

            byte[] bytes = (prefix + "resize\u0007hello").getBytes(StandardCharsets.US_ASCII);
            java.io.InputStream stream = (java.io.InputStream) ctor.newInstance(
                    new ByteArrayInputStream(bytes));
            probe.invoke(stream);
            TermAssert.equals(Boolean.TRUE, supported.invoke(stream), "resize 握手未识别");
            TermAssert.equals(Byte.valueOf((byte) 'h'), stream.read(), "握手后首字节错误");

            byte[] plain = (prefix + "plain\u0007XYZ").getBytes(StandardCharsets.US_ASCII);
            java.io.InputStream plainStream = (java.io.InputStream) ctor.newInstance(
                    new ByteArrayInputStream(plain));
            probe.invoke(plainStream);
            TermAssert.equals(Boolean.FALSE, supported.invoke(plainStream), "非 resize 握手误判");
            TermAssert.equals(Byte.valueOf((byte) 'X'), plainStream.read(), "非 resize 数据透传错误");
        });
    }
}
