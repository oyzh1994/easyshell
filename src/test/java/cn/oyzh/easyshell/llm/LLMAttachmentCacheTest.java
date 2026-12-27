package cn.oyzh.easyshell.llm;

import org.junit.After;
import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * LLMAttachmentCacheTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-09
 */
public class LLMAttachmentCacheTest {

    private Path root;

    /**
     * 执行cleanup处理
     *
     * @throws IOException 异常
     */
    @After
    public void cleanup() throws IOException {
        if (this.root != null && Files.exists(this.root)) {
            try (var files = Files.walk(this.root)) {
                for (Path path : files.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
    }

    /**
     * 执行copies文件Into缓存WithoutChangingContent处理
     *
     * @throws IOException 异常
     */
    @Test
    public void copiesFileIntoCacheWithoutChangingContent() throws IOException {
        this.root = Files.createTempDirectory("llm-attachment-cache-");
        Path source = Files.createTempFile("pasted-file-", ".txt");
        byte[] content = "cached attachment".getBytes(StandardCharsets.UTF_8);
        Files.write(source, content);

        File cached = LLMAttachmentCache.cacheFile(this.root, source.toFile());

        assertTrue(cached.isFile());
        assertTrue(cached.toPath().startsWith(this.root));
        assertEquals(source.getFileName().toString(), cached.getName());
        assertArrayEquals(content, Files.readAllBytes(cached.toPath()));
        Files.deleteIfExists(source);
    }

    /**
     * 校验普通短文本不被判为超大，避免误伤正常粘贴。
     */
    @Test
    public void shortTextIsNotLarge() {
        assertTrue(!LLMAttachmentCache.isLargeText(null));
        assertTrue(!LLMAttachmentCache.isLargeText(""));
        assertTrue(!LLMAttachmentCache.isLargeText("hello world"));
        // 恰好 3000 字符、200 行都不算超大（超过才算）
        assertTrue(!LLMAttachmentCache.isLargeText("a".repeat(LLMAttachmentCache.LARGE_TEXT_CHAR_LIMIT)));
        assertTrue(!LLMAttachmentCache.isLargeText(
                "x".repeat(LLMAttachmentCache.LARGE_TEXT_LINE_LIMIT - 1) + "\n"));
    }

    /**
     * 校验超过行数或字符数阈值都被判为超大。
     */
    @Test
    public void oversizedTextIsDetected() {
        // 字符数超阈值
        assertTrue(LLMAttachmentCache.isLargeText("a".repeat(LLMAttachmentCache.LARGE_TEXT_CHAR_LIMIT + 1)));
        // 行数超阈值（字符数很少）
        StringBuilder manyLines = new StringBuilder();
        for (int i = 0; i <= LLMAttachmentCache.LARGE_TEXT_LINE_LIMIT; i++) {
            manyLines.append("x\n");
        }
        assertTrue(LLMAttachmentCache.isLargeText(manyLines.toString()));
    }

    /**
     * 校验超大文本以 UTF-8 写入缓存，内容原样保留，文件名固定便于回查。
     */
    @Test
    public void cachesLargeTextAsUtf8File() throws IOException {
        this.root = Files.createTempDirectory("llm-attachment-cache-text-");
        String text = "第一行中文\nsecond line\n" + "z".repeat(3200);

        File cached = LLMAttachmentCache.cacheLargeText(this.root, text);

        assertTrue(cached.isFile());
        assertTrue(cached.toPath().startsWith(this.root));
        assertEquals("pasted-text.txt", cached.getName());
        assertEquals(text, Files.readString(cached.toPath(), StandardCharsets.UTF_8));
    }
}
