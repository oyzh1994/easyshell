package cn.oyzh.easyshell.ssh;

import cn.oyzh.common.log.JulLog;
import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;

/**
 * Windows GBK 控制台 BOM 残片清理的确定性回归。
 *
 * @author oyzh
 * @since 2026-10-23
 */
public final class ShellWindowsBomReaderRegression {

    /**
     * 构造ShellWindowsBomReaderRegression实例
     */
    private ShellWindowsBomReaderRegression() {
    }

    /**
     * 程序入口
     *
     * @param args 参数
     */
    public static void main(String[] args) {
        try {
            verify("\u9518?127.0.0.1 localhost", "127.0.0.1 localhost");
            verify("\u9518? 127.0.0.1 localhost", " 127.0.0.1 localhost");
            verify("\uFEFF# hosts", "# hosts");
            verify("line\r\n\u9518?127.0.0.1 localhost", "line\r\n127.0.0.1 localhost");
            verify("text \u9518? keep", "text \u9518? keep");
            verify("\u9518 keep", "\u9518 keep");
            verifyChunked("\u9518?127.0.0.1", "127.0.0.1");
            verifySingleCharRead("\u9518?127.0.0.1", "127.0.0.1");
            System.out.println("Windows BOM reader regression passed");
            System.exit(0);
        } catch (Throwable ex) {
            JulLog.error("Exception caught", ex);
            System.exit(1);
        }
    }

    /**
     * 验证
     *
     * @param input 输入
     * @param expected 参数
     * @throws IOException 异常
     */
    private static void verify(String input, String expected) throws IOException {
        try (ShellWindowsBomReader reader = new ShellWindowsBomReader(new StringReader(input))) {
            require(expected.equals(readAll(reader)), "unexpected BOM repair result for: " + input);
        }
    }

    /**
     * 验证Chunked
     *
     * @param input 输入
     * @param expected 参数
     * @throws IOException 异常
     */
    private static void verifyChunked(String input, String expected) throws IOException {
        try (ShellWindowsBomReader reader = new ShellWindowsBomReader(new ChunkedReader(input))) {
            require(expected.equals(readAll(reader)), "unexpected chunked BOM repair result");
        }
    }

    /**
     * 验证Single字符读取
     *
     * @param input 输入
     * @param expected 参数
     * @throws IOException 异常
     */
    private static void verifySingleCharRead(String input, String expected) throws IOException {
        try (ShellWindowsBomReader reader = new ShellWindowsBomReader(new StringReader(input))) {
            StringBuilder result = new StringBuilder();
            int ch;
            while ((ch = reader.read()) >= 0) {
                result.append((char) ch);
            }
            require(expected.equals(result.toString()), "unexpected single-char BOM repair result");
        }
    }

    /**
     * 读取All
     *
     * @param reader 读取器
     * @return 结果字符串
     * @throws IOException 异常
     */
    private static String readAll(Reader reader) throws IOException {
        StringBuilder result = new StringBuilder();
        char[] buffer = new char[64];
        int read;
        while ((read = reader.read(buffer, 0, buffer.length)) >= 0) {
            if (read > 0) {
                result.append(buffer, 0, read);
            }
        }
        return result.toString();
    }

    /**
     * 校验
     *
     * @param condition 条件
     * @param message 消息
     */
    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }

    private static final class ChunkedReader extends Reader {

        private final String value;
        private int offset;

        /**
         * 构造ChunkedReader实例
         *
         * @param value 值
         */
        private ChunkedReader(String value) {
            this.value = value;
        }

        @Override
        public int read(char[] buffer, int targetOffset, int length) {
            if (this.offset >= this.value.length()) {
                return -1;
            }
            buffer[targetOffset] = this.value.charAt(this.offset++);
            return 1;
        }

        @Override
        public void close() {
        }
    }
}
