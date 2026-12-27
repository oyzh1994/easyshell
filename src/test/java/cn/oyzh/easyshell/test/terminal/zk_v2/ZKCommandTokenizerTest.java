package cn.oyzh.easyshell.test.terminal.zk_v2;

import cn.oyzh.easyshell.terminal.zk2.ZKCommandTokenizer;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * ZKCommandTokenizerTest 测试类。
 *
 * @author oyzh
 * @since 2026-10-20
 */
public class ZKCommandTokenizerTest {

    /**
     * 执行tokenizesQuotedEscapedArguments处理
     */
    @Test
    public void tokenizesQuotedAndEscapedArguments() {
        assertEquals(List.of("create", "/node", "hello world", ""), ZKCommandTokenizer.tokenize(
                "create /node \"hello world\" \"\""));
        assertEquals(List.of("set", "/node", "a b"), ZKCommandTokenizer.tokenize(
                "set /node 'a b'"));
        assertEquals(List.of("set", "/node", "a b"), ZKCommandTokenizer.tokenize(
                "set /node a\\ b"));
    }

    /**
     * 执行rejectsUnterminatedQuote处理
     */
    @Test(expected = IllegalArgumentException.class)
    public void rejectsUnterminatedQuote() {
        ZKCommandTokenizer.tokenize("get \"/node");
    }
}
