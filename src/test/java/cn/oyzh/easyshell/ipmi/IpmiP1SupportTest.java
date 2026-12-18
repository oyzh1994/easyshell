package cn.oyzh.easyshell.ipmi;

import cn.oyzh.easyshell.domain.ShellConnect;
import org.junit.Test;
import org.metricshub.ipmi.client.IpmiAuthenticationException;
import org.metricshub.ipmi.client.IpmiClientException;
import org.metricshub.ipmi.client.IpmiConnectionException;
import org.metricshub.ipmi.client.IpmiTimeoutException;
import org.metricshub.ipmi.core.coding.commands.PrivilegeLevel;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * IPMI P1 支持类单元测试：连接高级选项（extras 存取与校验）、连接诊断分类、
 * 看门狗/自检结果解析与传感器趋势缓冲。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class IpmiP1SupportTest {

    /**
     * 高级选项默认值与 extras 往返
     */
    @Test
    public void optionsDefaultsAndExtrasRoundTrip() {
        ShellConnect connect = new ShellConnect();
        assertEquals(ShellIpmiOptions.DEFAULT_CIPHER_SUITE, ShellIpmiOptions.getCipherSuite(connect));
        assertEquals(PrivilegeLevel.Administrator, ShellIpmiOptions.getPrivilege(connect));
        assertEquals(ShellIpmiOptions.DEFAULT_RETRIES, ShellIpmiOptions.getRetries(connect));
        assertEquals(ShellIpmiOptions.DEFAULT_MESSAGE_TIMEOUT_MS, ShellIpmiOptions.getMessageTimeout(connect));
        assertNull("未写入时不应生成 extras", connect.getExtras());

        ShellIpmiOptions.apply(connect, 8, PrivilegeLevel.Operator, 5, 3500);
        assertEquals(8, ShellIpmiOptions.getCipherSuite(connect));
        assertEquals(PrivilegeLevel.Operator, ShellIpmiOptions.getPrivilege(connect));
        assertEquals(5, ShellIpmiOptions.getRetries(connect));
        assertEquals(3500, ShellIpmiOptions.getMessageTimeout(connect));
        assertNotNull("高级选项应写入 extras 字段", connect.getExtras());
        assertTrue(connect.containsExtra(ShellIpmiOptions.EXTRA_CIPHER_SUITE));
        assertTrue(connect.containsExtra(ShellIpmiOptions.EXTRA_PRIVILEGE));
        assertTrue(connect.containsExtra(ShellIpmiOptions.EXTRA_RETRIES));
        assertTrue(connect.containsExtra(ShellIpmiOptions.EXTRA_MESSAGE_TIMEOUT));

        ShellConnect other = new ShellConnect();
        assertEquals("另一个连接的选项不应受影响", 3, ShellIpmiOptions.getCipherSuite(other));
        assertNull(other.getExtras());

        // JSON 往返后可继续读写
        ShellIpmiOptions.setPrivilege(connect, PrivilegeLevel.User);
        assertEquals(PrivilegeLevel.User, ShellIpmiOptions.getPrivilege(connect));
        assertEquals(8, ShellIpmiOptions.getCipherSuite(connect));
    }

    /**
     * 非法值与区间钳制
     */
    @Test
    public void optionsValidateAndClamp() {
        ShellConnect connect = new ShellConnect();
        connect.putExtra(ShellIpmiOptions.EXTRA_CIPHER_SUITE, 4);
        assertEquals("不支持的加密套件应回退默认 3", 3, ShellIpmiOptions.getCipherSuite(connect));
        connect.putExtra(ShellIpmiOptions.EXTRA_CIPHER_SUITE, "17");
        assertEquals("字符串数字应可解析", 17, ShellIpmiOptions.getCipherSuite(connect));

        connect.putExtra(ShellIpmiOptions.EXTRA_PRIVILEGE, "operator");
        assertEquals(PrivilegeLevel.Operator, ShellIpmiOptions.getPrivilege(connect));
        connect.putExtra(ShellIpmiOptions.EXTRA_PRIVILEGE, "USER");
        assertEquals(PrivilegeLevel.User, ShellIpmiOptions.getPrivilege(connect));
        connect.putExtra(ShellIpmiOptions.EXTRA_PRIVILEGE, "invalid");
        assertEquals(PrivilegeLevel.Administrator, ShellIpmiOptions.getPrivilege(connect));

        ShellIpmiOptions.setRetries(connect, -1);
        assertEquals(0, ShellIpmiOptions.getRetries(connect));
        ShellIpmiOptions.setRetries(connect, 99);
        assertEquals(10, ShellIpmiOptions.getRetries(connect));
        ShellIpmiOptions.setMessageTimeout(connect, 10);
        assertEquals(200, ShellIpmiOptions.getMessageTimeout(connect));
        ShellIpmiOptions.setMessageTimeout(connect, 999999);
        assertEquals(30000, ShellIpmiOptions.getMessageTimeout(connect));

        assertTrue(ShellIpmiOptions.isSupportedCipherSuite(2));
        assertTrue(ShellIpmiOptions.isSupportedCipherSuite(17));
        assertFalse(ShellIpmiOptions.isSupportedCipherSuite(0));
        assertFalse(ShellIpmiOptions.isSupportedCipherSuite(4));
        assertFalse(ShellIpmiOptions.isSupportedCipherSuite(19));
    }

    /**
     * 连接失败诊断分类
     */
    @Test
    public void diagnosisCategories() {
        IpmiAuthenticationException auth = new IpmiAuthenticationException(
                "The BMC refused the login: wrong password", new Exception("Authentication check failed"));
        assertEquals(IpmiDiagnosis.Category.AUTHENTICATION_FAILED, IpmiDiagnosis.diagnose(auth));
        assertEquals(IpmiDiagnosis.Category.AUTHENTICATION_FAILED, IpmiDiagnosis.diagnose(
                new IpmiClientException("The BMC could not set the session to the Administrator privilege")));

        IpmiClientException cipher = new IpmiClientException(
                "The BMC lists no cipher suite and refused each of [3]");
        assertEquals(IpmiDiagnosis.Category.CIPHER_SUITE_MISMATCH, IpmiDiagnosis.diagnose(cipher));
        assertEquals(IpmiDiagnosis.Category.CIPHER_SUITE_MISMATCH, IpmiDiagnosis.diagnose(
                new IpmiClientException("The BMC does not support IPMI 2.0 / RMCP+")));

        assertEquals(IpmiDiagnosis.Category.TIMEOUT,
                IpmiDiagnosis.diagnose(new IpmiTimeoutException("The IPMI connection did not complete within PT5S")));

        assertEquals(IpmiDiagnosis.Category.PORT_UNREACHABLE, IpmiDiagnosis.diagnose(
                new IpmiConnectionException("No reply from host:623 to the session setup", new Exception("timeout"))));
        assertEquals(IpmiDiagnosis.Category.PORT_UNREACHABLE, IpmiDiagnosis.diagnose(
                new IpmiClientException("Cannot connect to host:623", new java.net.ConnectException("Connection refused"))));
        assertEquals(IpmiDiagnosis.Category.PORT_UNREACHABLE,
                IpmiDiagnosis.diagnose(new java.net.UnknownHostException("unknown-host")));

        assertEquals(IpmiDiagnosis.Category.UNKNOWN, IpmiDiagnosis.diagnose(new IllegalStateException("boom")));
        assertEquals(IpmiDiagnosis.Category.UNKNOWN, IpmiDiagnosis.diagnose(null));

        // 认证失败优先于超时/连接文本
        IpmiTimeoutException wrappedAuth = new IpmiTimeoutException("timeout", auth);
        assertEquals(IpmiDiagnosis.Category.AUTHENTICATION_FAILED, IpmiDiagnosis.diagnose(wrappedAuth));
    }

    /**
     * 诊断排查建议非空且按类别区分
     */
    @Test
    public void diagnosisAdviceDistinct() {
        String auth = IpmiDiagnosis.advice(IpmiDiagnosis.Category.AUTHENTICATION_FAILED);
        String cipher = IpmiDiagnosis.advice(IpmiDiagnosis.Category.CIPHER_SUITE_MISMATCH);
        String timeout = IpmiDiagnosis.advice(IpmiDiagnosis.Category.TIMEOUT);
        String unreachable = IpmiDiagnosis.advice(IpmiDiagnosis.Category.PORT_UNREACHABLE);
        String unknown = IpmiDiagnosis.advice(IpmiDiagnosis.Category.UNKNOWN);
        for (String text : List.of(auth, cipher, timeout, unreachable, unknown)) {
            assertNotNull(text);
            assertFalse("诊断建议不应为空", text.isBlank());
        }
        assertNotEquals(auth, cipher);
        assertNotEquals(auth, timeout);
        assertNotEquals(timeout, unreachable);
        assertNotEquals(cipher, unreachable);
    }

    /**
     * 看门狗响应解析与名称、摘要
     */
    @Test
    public void watchdogParseAndNames() {
        IpmiWatchdog running = IpmiWatchdog.parse(new byte[]{0x04, 0x00, 0x00, 0x00, 0x2C, 0x01});
        assertNotNull(running);
        assertEquals(IpmiWatchdog.USE_SMS_OS, running.getTimerUse());
        assertEquals("SMS/OS", running.getTimerUseName());
        assertEquals(IpmiWatchdog.ACTION_NONE, running.getTimeoutAction());
        assertEquals("No action", running.getTimeoutActionName());
        assertEquals("None", running.getPreTimeoutInterruptName());
        assertEquals(30.0, running.getInitialCountdownSeconds(), 0.001);
        assertEquals(30.0, running.getPresentCountdownSeconds(), 0.001);
        assertTrue("倒计时大于 0 应视为运行中", running.isRunning());
        assertTrue(running.summary().contains("Running"));
        assertTrue(running.summary().contains("SMS/OS"));

        IpmiWatchdog withPresent = IpmiWatchdog.parse(new byte[]{0x43, 0x13, 0x05, 0x00, 0x2C, 0x01, 0x0F, 0x00});
        assertNotNull(withPresent);
        assertEquals(3, withPresent.getTimerUse());
        assertEquals("OS Load", withPresent.getTimerUseName());
        assertEquals(3, withPresent.getTimeoutAction());
        assertEquals("Power cycle", withPresent.getTimeoutActionName());
        assertEquals("SMI", withPresent.getPreTimeoutInterruptName());
        assertEquals(30.0, withPresent.getInitialCountdownSeconds(), 0.001);
        assertEquals(1.5, withPresent.getPresentCountdownSeconds(), 0.001);
        assertTrue(withPresent.isRunning());

        IpmiWatchdog stopped = IpmiWatchdog.parse(new byte[]{0x04, 0x00, 0x00, 0x00, 0x00, 0x00});
        assertNotNull(stopped);
        assertFalse("倒计时为 0 且未置运行位应视为停止", stopped.isRunning());
        assertTrue(stopped.summary().contains("Stopped"));

        // Timer Use bit6(0x40) 运行标志：倒计时为 0 但置位时也应视为运行中；停止请求（0x04）不置位
        IpmiWatchdog runningFlag = IpmiWatchdog.parse(new byte[]{0x44, 0x00, 0x00, 0x00, 0x00, 0x00});
        assertNotNull(runningFlag);
        assertEquals(IpmiWatchdog.USE_SMS_OS, runningFlag.getTimerUse());
        assertTrue("Timer Use 运行位应置位", (0x44 & IpmiWatchdog.USE_FLAG_RUNNING) != 0);
        assertTrue("置运行位应视为运行中", runningFlag.isRunning());
        assertEquals(0.0, runningFlag.getInitialCountdownSeconds(), 0.001);
        assertFalse("未置运行位且倒计时为 0 应为停止",
                IpmiWatchdog.parse(new byte[]{0x04, 0x00, 0x00, 0x00, 0x00, 0x00}).isRunning());

        assertNull(IpmiWatchdog.parse(null));
        assertNull(IpmiWatchdog.parse(new byte[]{0x04, 0x00}));
    }

    /**
     * 自检结果解析与错误位图
     */
    @Test
    public void selfTestResultParseAndProblems() {
        IpmiSelfTestResult passed = IpmiSelfTestResult.parse(new byte[]{0x55});
        assertNotNull(passed);
        assertTrue(passed.isPassed());
        assertFalse(passed.isCorrupted());
        assertTrue(passed.problems().isEmpty());

        IpmiSelfTestResult notImplemented = IpmiSelfTestResult.parse(new byte[]{0x56, 0x00});
        assertTrue(notImplemented.isNotImplemented());

        IpmiSelfTestResult corrupted = IpmiSelfTestResult.parse(new byte[]{0x57, 0x05});
        assertTrue(corrupted.isCorrupted());
        assertFalse(corrupted.isPassed());
        List<String> problems = corrupted.problems();
        assertEquals(2, problems.size());
        assertTrue(problems.get(0).contains("SEL"));
        assertTrue(problems.get(1).contains("FRU"));

        IpmiSelfTestResult fatal = IpmiSelfTestResult.parse(new byte[]{0x58, (byte) 0x80});
        assertTrue(fatal.isFatal());
        assertEquals(1, fatal.problems().size());
        assertTrue(fatal.problems().get(0).contains("sensor"));

        assertNull(IpmiSelfTestResult.parse(null));
        assertNull(IpmiSelfTestResult.parse(new byte[0]));
    }

    /**
     * 传感器趋势环形缓冲：超限驱逐、隔离与清空
     */
    @Test
    public void sensorTrendRingBuffer() {
        IpmiSensorTrend trend = new IpmiSensorTrend();
        for (int i = 1; i <= IpmiSensorTrend.MAX_SAMPLES + 30; i++) {
            trend.record(1, i * 0.5, i * 1000L);
        }
        trend.record(2, 42.0, 9999L);
        assertEquals(IpmiSensorTrend.MAX_SAMPLES, trend.size(1));
        List<IpmiSensorTrend.Sample> samples = trend.samples(1);
        assertEquals(IpmiSensorTrend.MAX_SAMPLES, samples.size());
        assertEquals("应驱逐最早 30 个采样", 31L * 1000L, samples.get(0).getTimestamp());
        assertEquals(31 * 0.5, samples.get(0).getValue(), 0.001);
        assertEquals((IpmiSensorTrend.MAX_SAMPLES + 30) * 1000L, samples.get(samples.size() - 1).getTimestamp());
        assertEquals(1, trend.size(2));
        assertEquals(42.0, trend.samples(2).get(0).getValue(), 0.001);
        assertEquals(0, trend.size(3));
        assertTrue(trend.samples(3).isEmpty());

        trend.clear();
        assertEquals(0, trend.size(1));
        assertEquals(0, trend.size(2));
    }
}
