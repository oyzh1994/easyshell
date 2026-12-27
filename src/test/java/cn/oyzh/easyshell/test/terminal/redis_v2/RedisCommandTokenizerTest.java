package cn.oyzh.easyshell.test.terminal.redis_v2;

import cn.oyzh.easyshell.query.redis.ShellRedisQueryParam;
import cn.oyzh.easyshell.terminal.redis2.RedisCommandTokenizer;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * RedisCommandTokenizerTest 测试类。
 *
 * @author oyzh
 * @since 2026-10-20
 */
public class RedisCommandTokenizerTest {

    /**
     * 执行tokenizesQuotedEscapedArguments处理
     */
    @Test
    public void tokenizesQuotedAndEscapedArguments() {
        assertEquals(List.of("set", "key", "hello world", ""), RedisCommandTokenizer.tokenize(
                "set key \"hello world\" \"\""));
        assertEquals(List.of("set", "key", "a b"), RedisCommandTokenizer.tokenize("set key 'a b'"));
        assertEquals(List.of("set", "key", "a b"), RedisCommandTokenizer.tokenize("set key a\\ b"));
    }

    /**
     * 执行rejectsUnterminatedQuote处理
     */
    @Test(expected = IllegalArgumentException.class)
    public void rejectsUnterminatedQuote() {
        RedisCommandTokenizer.tokenize("get \"key");
    }

    /**
     * 查询ParametersUseSameTokenizer
     */
    @Test
    public void queryParametersUseTheSameTokenizer() {
        ShellRedisQueryParam param = new ShellRedisQueryParam();
        param.setContent("set key \"hello world\"");
        assertEquals(List.of("set", "key", "hello world"), param.getParams());
    }
}
