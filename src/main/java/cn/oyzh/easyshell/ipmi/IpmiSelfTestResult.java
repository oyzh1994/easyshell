package cn.oyzh.easyshell.ipmi;

import java.util.ArrayList;
import java.util.List;

/**
 * BMC 自检结果（Get Self Test Results，App 0x06/0x04）。
 *
 * <p>响应首字节为自检结果码：0x55 通过、0x56 未实现、0x57 数据/设备损坏、0x58 致命硬件错误；
 * 第二字节为硬件错误位图（仅在 0x57/0x58 时有意义）。</p>
 *
 * @author oyzh
 * @since 2026-12-18
 */
public final class IpmiSelfTestResult {

    /**
     * 自检通过
     */
    public static final int CODE_OK = 0x55;

    /**
     * 自检功能未实现
     */
    public static final int CODE_NOT_IMPLEMENTED = 0x56;

    /**
     * 数据或设备损坏
     */
    public static final int CODE_CORRUPTED = 0x57;

    /**
     * 致命硬件错误
     */
    public static final int CODE_FATAL = 0x58;

    /**
     * 结果码（0x55/0x56/0x57/0x58 等）
     */
    private final int result;

    /**
     * 硬件错误明细位图
     */
    private final int detail;

    /**
     * 构造自检结果
     *
     * @param result 结果码
     * @param detail 硬件错误位图
     */
    public IpmiSelfTestResult(int result, int detail) {
        this.result = result & 0xFF;
        this.detail = detail & 0xFF;
    }

    /**
     * 解析 Get Self Test Results 响应数据
     *
     * @param data 响应数据
     * @return 自检结果，数据为空返回 null
     */
    public static IpmiSelfTestResult parse(byte[] data) {
        if (data == null || data.length < 1) {
            return null;
        }
        int result = data[0] & 0xFF;
        int detail = data.length >= 2 ? data[1] & 0xFF : 0;
        return new IpmiSelfTestResult(result, detail);
    }

    /**
     * 获取结果码
     *
     * @return 结果码
     */
    public int getResult() {
        return result;
    }

    /**
     * 获取硬件错误位图
     *
     * @return 位图
     */
    public int getDetail() {
        return detail;
    }

    /**
     * 是否自检通过
     *
     * @return 通过返回 true
     */
    public boolean isPassed() {
        return result == CODE_OK;
    }

    /**
     * 是否未实现自检
     *
     * @return 未实现返回 true
     */
    public boolean isNotImplemented() {
        return result == CODE_NOT_IMPLEMENTED;
    }

    /**
     * 是否数据/设备损坏
     *
     * @return 损坏返回 true
     */
    public boolean isCorrupted() {
        return result == CODE_CORRUPTED;
    }

    /**
     * 是否致命硬件错误
     *
     * @return 致命错误返回 true
     */
    public boolean isFatal() {
        return result == CODE_FATAL;
    }

    /**
     * 获取硬件错误明细列表（标准 IPMI 技术描述）
     *
     * @return 错误明细，无错误返回空列表
     */
    public List<String> problems() {
        List<String> problems = new ArrayList<>();
        if (result != CODE_CORRUPTED && result != CODE_FATAL) {
            return problems;
        }
        if ((detail & 0x01) != 0) {
            problems.add("Cannot access SEL device");
        }
        if ((detail & 0x02) != 0) {
            problems.add("Cannot access SDR repository");
        }
        if ((detail & 0x04) != 0) {
            problems.add("Cannot access BMC FRU device");
        }
        if ((detail & 0x08) != 0) {
            problems.add("IPMB signal lines do not respond");
        }
        if ((detail & 0x10) != 0) {
            problems.add("SDR repository empty");
        }
        if ((detail & 0x20) != 0) {
            problems.add("Internal Use Area of BMC FRU corrupted");
        }
        if ((detail & 0x40) != 0) {
            problems.add("Controller update boot block corrupted");
        }
        if ((detail & 0x80) != 0) {
            problems.add("At least one sensor is in hardware error state");
        }
        return problems;
    }
}
