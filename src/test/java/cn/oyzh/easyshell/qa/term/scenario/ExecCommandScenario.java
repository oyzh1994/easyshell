package cn.oyzh.easyshell.qa.term.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.term.TermAssert;
import cn.oyzh.easyshell.qa.term.TermDriver;
import cn.oyzh.easyshell.qa.term.TermScenario;

import java.lang.reflect.Method;

/**
 * SSH 专有场景：远端命令 PATH 注入包装。
 *
 * <p>{@code ShellExecCommandResolver} 为包级可见，测试通过反射调用其静态
 * resolve 方法，覆盖 POSIX / CSH / CMD / PowerShell 及不安全路径回退。
 * PATH 注入只存在于 SSH 执行通道，其他协议记 SKIP。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class ExecCommandScenario implements TermScenario {

    private static final String NAME = "exec-command";

    private static final String RESOLVER = "cn.oyzh.easyshell.ssh.ShellExecCommandResolver";

    private static final String FAMILY = "cn.oyzh.easyshell.ssh.ShellExecCommandResolver$Family";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(TermDriver driver, CoverageMatrix matrix) {
        if (!driver.supportsExec()) {
            TermAssert.skip(driver, matrix, NAME, "exec-resolve", "协议不具备远端命令 PATH 注入");
            return;
        }
        TermAssert.check(driver, matrix, NAME, "exec-resolve", () -> this.verify());
    }

    /**
     * 按名字取枚举常量（规避泛型边界）。
     *
     * @param enumType 枚举类
     * @param name     常量名
     * @return 常量
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object enumValue(Class<?> enumType, String name) {
        return Enum.valueOf((Class) enumType, name);
    }

    /**
     * 反射调用包级可见的 resolve 方法。
     *
     * @throws Exception 反射异常
     */
    private void verify() throws Exception {
        Class<?> resolver = Class.forName(RESOLVER);
        Class<?> family = Class.forName(FAMILY);
        Method resolve = resolver.getDeclaredMethod("resolve", String.class, String.class, family);
        resolve.setAccessible(true);
        Object posix = enumValue(family, "POSIX");
        Object csh = enumValue(family, "CSH");
        Object cmd = enumValue(family, "CMD");
        Object powershell = enumValue(family, "POWERSHELL");

        String resolved = (String) resolve.invoke(null, "echo ok", "/custom/bin", posix);
        TermAssert.isTrue(resolved.contains("PATH='/custom/bin':\"$PATH\"; export PATH; "),
                "POSIX PATH 注入片段缺失: " + resolved);
        TermAssert.isTrue(resolved.endsWith("echo ok"), "POSIX 原命令未保留: " + resolved);

        TermAssert.equals("setenv PATH '/custom/bin':\"$PATH\"; echo ok",
                resolve.invoke(null, "echo ok", "/custom/bin", csh), "CSH 包装错误");

        String unsafe = "echo safe";
        TermAssert.equals(unsafe, resolve.invoke(null, unsafe, "C:/bad\"path", cmd),
                "CMD 不安全路径未回退");
        TermAssert.equals(unsafe, resolve.invoke(null, unsafe, "C:/bad\rpath", powershell),
                "PowerShell 不安全路径未回退");
    }
}
