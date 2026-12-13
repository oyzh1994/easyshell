package cn.oyzh.easyshell.db.data;

import cn.oyzh.common.file.FileUtil;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * 数据转储 / 运行 SQL 文件读取工具。
 *
 * <p>Windows 导出的 SQL 文件常带 UTF-8 BOM。BOM 不是 SQL 内容，进入语句拆分器后会让首条
 * 语句变成不可执行的乱码，因此所有运行 SQL 入口统一从这里读取并去掉文件头 BOM。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public final class ShellDataFileUtil {

    private ShellDataFileUtil() {
    }

    /**
     * 去掉 UTF-8 BOM。
     *
     * @param content 文件内容
     * @return 去掉 BOM 后的内容
     */
    public static String stripBom(String content) {
        if (content != null && !content.isEmpty() && content.charAt(0) == '\uFEFF') {
            return content.substring(1);
        }
        return content;
    }

    /**
     * 以 UTF-8 读取文件并去掉 BOM。
     *
     * @param file 文件
     * @return 文件内容
     * @throws Exception 异常
     */
    public static String readUtf8String(File file) throws Exception {
        // 直接按字节解码，不能用 BufferedReader.readLine：数据值里的 CRLF 属于 SQL 内容，不能被规范化。
        return stripBom(Files.readString(file.toPath(), StandardCharsets.UTF_8));
    }

    /**
     * 以 UTF-8 打开文件并跳过 BOM，供逐行解析的运行 SQL 处理器使用。
     *
     * @param file 文件
     * @return 已跳过 BOM 的读取器
     * @throws Exception 异常
     */
    public static BufferedReader getUtf8Reader(File file) throws Exception {
        BufferedReader reader = FileUtil.getReader(file, StandardCharsets.UTF_8);
        reader.mark(1);
        int first = reader.read();
        if (first >= 0 && first != 0xFEFF) {
            reader.reset();
        }
        // BufferedReader.readLine() 会吞掉 CR，数据值里的 CRLF 属于 SQL 内容，必须原样保留。
        return new SqlLineReader(reader);
    }

    /**
     * 只保留 LF 作为行结束符，CR 仍留在行内容里，避免把 SQL 字符串中的 CRLF 规范化。
     */
    private static final class SqlLineReader extends BufferedReader {

        private SqlLineReader(Reader reader) {
            super(reader);
        }

        @Override
        public String readLine() throws IOException {
            StringBuilder line = new StringBuilder();
            int value;
            while ((value = this.read()) >= 0) {
                if (value == '\n') {
                    return line.toString();
                }
                line.append((char) value);
            }
            return line.isEmpty() ? null : line.toString();
        }
    }
}
