package cn.oyzh.easyshell.llm;

import dev.langchain4j.data.message.Content;
import dev.langchain4j.data.message.ImageContent;
import dev.langchain4j.data.message.PdfFileContent;
import dev.langchain4j.data.message.TextContent;
import org.junit.After;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * LLMFileContentUtilTest 测试类。
 *
 * @author oyzh
 * @since 2026-10-31
 */
public class LLMFileContentUtilTest {

    private final List<Path> tempFiles = new ArrayList<>();

    /**
     * 执行cleanup处理
     *
     * @throws IOException 异常
     */
    @After
    public void cleanup() throws IOException {
        for (Path file : this.tempFiles) {
            Files.deleteIfExists(file);
        }
    }

    /**
     * 执行converts文本文件Prompt处理
     *
     * @throws IOException 异常
     */
    @Test
    public void convertsTextFileWithPrompt() throws IOException {
        Path file = this.temp("sample.txt", "hello\n世界".getBytes(StandardCharsets.UTF_8));

        List<Content> contents = LLMFileContentUtil.toUserContents("分析一下", file.toFile());

        assertEquals(1, contents.size());
        String text = ((TextContent) contents.get(0)).text();
        assertTrue(text.contains("分析一下"));
        assertTrue(text.contains("sample.txt"));
        assertTrue(text.contains("hello\n世界"));
    }

    /**
     * 多附件会全部进入请求内容，用户提示只出现一次。
     */
    @Test
    public void convertsMultipleFilesWithSinglePrompt() throws IOException {
        Path first = this.temp("first.txt", "alpha".getBytes(StandardCharsets.UTF_8));
        Path second = this.temp("second.md", "beta".getBytes(StandardCharsets.UTF_8));

        List<Content> contents = LLMFileContentUtil.toUserContents(
                "一起分析", List.of(first.toFile(), second.toFile()));

        assertEquals(2, contents.size());
        String combined = ((TextContent) contents.get(0)).text()
                + ((TextContent) contents.get(1)).text();
        assertTrue(combined.contains("first.txt"));
        assertTrue(combined.contains("alpha"));
        assertTrue(combined.contains("second.md"));
        assertTrue(combined.contains("beta"));
        assertEquals(1, combined.split("一起分析", -1).length - 1);
    }

    /**
     * 执行convertsAttachmentWithoutPrompt处理
     *
     * @throws IOException 异常
     */
    @Test
    public void convertsAttachmentWithoutPrompt() throws IOException {
        Path file = this.temp("only-file.txt", "attachment".getBytes(StandardCharsets.UTF_8));

        List<Content> contents = LLMFileContentUtil.toUserContents("", file.toFile());

        assertEquals(1, contents.size());
        String text = ((TextContent) contents.get(0)).text();
        assertTrue(text.contains("only-file.txt"));
        assertTrue(text.contains("attachment"));
    }

    /**
     * 执行decodesGbk文本文件处理
     *
     * @throws IOException 异常
     */
    @Test
    public void decodesGbkTextFile() throws IOException {
        Path file = this.temp("server.log", "中文日志".getBytes(Charset.forName("GB18030")));

        List<Content> contents = LLMFileContentUtil.toUserContents(null, file.toFile());

        String text = ((TextContent) contents.get(0)).text();
        assertTrue(text.contains("中文日志"));
    }

    /**
     * 执行decodesUtf16文本文件Bom处理
     *
     * @throws IOException 异常
     */
    @Test
    public void decodesUtf16TextFileWithBom() throws IOException {
        byte[] body = "UTF-16文本".getBytes(StandardCharsets.UTF_16LE);
        byte[] content = new byte[body.length + 2];
        content[0] = (byte) 0xFF;
        content[1] = (byte) 0xFE;
        System.arraycopy(body, 0, content, 2, body.length);
        Path file = this.temp("utf16.txt", content);

        List<Content> contents = LLMFileContentUtil.toUserContents(null, file.toFile());

        String text = ((TextContent) contents.get(0)).text();
        assertTrue(text.contains("UTF-16文本"));
    }

    /**
     * 执行converts图片文件处理
     *
     * @throws IOException 异常
     */
    @Test
    public void convertsImageFile() throws IOException {
        byte[] png = new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0, 0};
        Path file = this.temp("image.png", png);

        List<Content> contents = LLMFileContentUtil.toUserContents("看图", file.toFile());

        assertEquals(2, contents.size());
        assertTrue(contents.get(0) instanceof TextContent);
        assertTrue(contents.get(1) instanceof ImageContent);
    }

    /**
     * 执行convertsPdf文件处理
     *
     * @throws IOException 异常
     */
    @Test
    public void convertsPdfFile() throws IOException {
        Path file = this.temp("document.pdf", "%PDF-1.4\n%%EOF".getBytes(StandardCharsets.US_ASCII));

        List<Content> contents = LLMFileContentUtil.toUserContents("总结", file.toFile());

        assertEquals(2, contents.size());
        assertTrue(contents.get(0) instanceof TextContent);
        assertTrue(contents.get(1) instanceof PdfFileContent);
    }

    /**
     * 执行classifiesAttachmentTypesWithoutReading内容处理
     *
     * @throws IOException 异常
     */
    @Test
    public void classifiesAttachmentTypesWithoutReadingTheBody() throws IOException {
        assertEquals(LLMFileContentType.IMAGE,
                LLMFileContentUtil.contentType(this.temp("photo.jpg", new byte[0]).toFile()));
        assertEquals(LLMFileContentType.PDF,
                LLMFileContentUtil.contentType(this.temp("doc.pdf", new byte[0]).toFile()));
        assertEquals(LLMFileContentType.AUDIO,
                LLMFileContentUtil.contentType(this.temp("voice.mp3", new byte[0]).toFile()));
        assertEquals(LLMFileContentType.VIDEO,
                LLMFileContentUtil.contentType(this.temp("clip.mp4", new byte[0]).toFile()));
        assertEquals(LLMFileContentType.TEXT,
                LLMFileContentUtil.contentType(this.temp("notes.md", new byte[0]).toFile()));
    }

    /**
     * 执行rejectsUnknownBinary文件处理
     *
     * @throws IOException 异常
     */
    @Test
    public void rejectsUnknownBinaryFile() throws IOException {
        Path file = this.temp("archive.bin", new byte[]{0, 1, 2, 3, 4});

        try {
            LLMFileContentUtil.toUserContents(null, file.toFile());
            fail("binary file should be rejected");
        } catch (IllegalArgumentException ex) {
            assertTrue(ex.getMessage().contains("archive.bin"));
        }
    }

    /**
     * 获取临时
     *
     * @param suffix 后缀
     * @param content 参数
     * @return 处理结果
     * @throws IOException 异常
     */
    private Path temp(String suffix, byte[] content) throws IOException {
        Path file = Files.createTempFile("llm-file-", "-" + suffix);
        Files.write(file, content);
        this.tempFiles.add(file);
        return file;
    }
}
