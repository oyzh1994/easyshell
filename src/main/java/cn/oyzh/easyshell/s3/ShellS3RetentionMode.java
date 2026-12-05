package cn.oyzh.easyshell.s3;

/**
 * S3 对象锁定保留模式。
 *
 * @author oyzh
 * @since 2026-10-09
 */
public enum ShellS3RetentionMode {

    COMPLIANCE,

    GOVERNANCE;

    /**
     * 获取索引
     *
     * @param index 索引
     * @return 处理结果
     */
    public static ShellS3RetentionMode ofIndex(int index) {
        return index == 0 ? COMPLIANCE : GOVERNANCE;
    }

    /**
     * 转换为索引
     *
     * @return 处理结果
     */
    public int toIndex() {
        return this == COMPLIANCE ? 0 : 1;
    }
}
