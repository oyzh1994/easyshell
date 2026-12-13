package cn.oyzh.easyshell.qa.term.scenario;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.term.AbstractTermDriver;
import cn.oyzh.easyshell.qa.term.TermAssert;
import cn.oyzh.easyshell.qa.term.TermDriver;
import cn.oyzh.easyshell.qa.term.TermScenario;

import java.nio.charset.StandardCharsets;

/**
 * 通用场景：连接类型判定、客户端工厂分派与连接配置解析。
 *
 * <p>覆盖每种终端协议：type 字符串与 {@code isXxxType()} 谓词一致、工厂按类型
 * 创建正确的客户端类、host:port / IPv6 / 无效端口解析、字符集/终端类型/超时
 * 默认值。任一步失败都会让对应协议的单元格变红。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class ConnectTypeScenario implements TermScenario {

    private static final String NAME = "connect-type";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(TermDriver driver, CoverageMatrix matrix) {
        TermAssert.check(driver, matrix, NAME, "type-predicate", () -> {
            ShellConnect connect = driver.newConnect();
            TermAssert.equals(driver.type(), connect.getType(), "类型字符串不符");
            TermAssert.isTrue(driver.matchesType(connect), "类型谓词未命中: " + driver.id());
            TermAssert.isTrue(connect.isTermType(), "终端类型谓词应为 true: " + driver.id());
        });

        TermAssert.check(driver, matrix, NAME, "client-factory", () -> {
            ShellBaseClient client = driver.newClient();
            TermAssert.isTrue(driver.clientClass().isInstance(client),
                    "工厂返回类型错误，期望 " + driver.clientClass().getName()
                            + " 实际 " + client.getClass().getName());
        });

        TermAssert.check(driver, matrix, NAME, "host-port", () -> {
            ShellConnect connect = driver.newConnect();
            connect.setHost(AbstractTermDriver.TEST_HOST);
            TermAssert.equals("127.0.0.1", connect.hostIp(), "IPv4 hostIp 解析错误");
            TermAssert.equals(22222, connect.hostPort(), "IPv4 hostPort 解析错误");
            connect.setHost("[::1]:2222");
            TermAssert.equals("::1", connect.hostIp(), "IPv6 hostIp 解析错误");
            TermAssert.equals(2222, connect.hostPort(), "IPv6 hostPort 解析错误");
            connect.setHost("127.0.0.1:bad");
            TermAssert.equals(-1, connect.hostPort(), "非法端口应返回 -1");
        });

        TermAssert.check(driver, matrix, NAME, "config-default", () -> {
            ShellConnect connect = driver.newConnect();
            TermAssert.equals(StandardCharsets.UTF_8,
                    java.nio.charset.Charset.forName(connect.getCharset()), "字符集配置错误");
            TermAssert.equals("xterm-256color", connect.getTermType(), "终端类型配置错误");
            TermAssert.equals(6000, connect.connectTimeOutMs(), "超时毫秒值错误");
            TermAssert.equals("qa-term-" + driver.id(), connect.getName(), "连接名错误");
        });
    }
}
