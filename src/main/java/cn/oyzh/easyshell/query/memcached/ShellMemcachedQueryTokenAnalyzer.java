package cn.oyzh.easyshell.query.memcached;

import cn.oyzh.common.util.ArrayUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.util.TextUtil;
import cn.oyzh.easyshell.terminal.memcached.MemcachedCommandRegistry;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * memcached查询token解析器
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedQueryTokenAnalyzer extends DBQueryTokenAnalyzer<ShellMemcachedQueryPromptItem, ShellMemcachedQueryToken> {

    /**
     * 单例
     */
    public static final ShellMemcachedQueryTokenAnalyzer INSTANCE = new ShellMemcachedQueryTokenAnalyzer();

    /**
     * 可用参数提示
     */
    public static final List<String> OPTIONS = List.of(
            "--exptime", "-e", "--flags", "-f", "--cas"
    );

    @Override
    public ShellMemcachedQueryToken currentToken(String input, int currentIndex) {
        try {
            if (StringUtil.isEmpty(input) || currentIndex <= 0 || currentIndex > input.length()) {
                return null;
            }
            ShellMemcachedQueryToken token = new ShellMemcachedQueryToken();
            String content = input.substring(0, currentIndex);
            int tokenIndex = 0;
            Character tokenType = null;
            if (content.contains(" ") || content.contains("-")) {
                char[] chars = ArrayUtil.reverse(content.toCharArray());
                for (int i = 0; i < chars.length; i++) {
                    char c = chars[i];
                    if (c == '\n') {
                        return null;
                    }
                    if (c == ' ') {
                        tokenType = c;
                        tokenIndex = chars.length - i;
                        break;
                    }
                    if (c == '-') {
                        tokenType = c;
                        tokenIndex = chars.length - i - 1;
                        break;
                    }
                }
            }
            String tokenContent = content.substring(tokenIndex);
            token.setToken(tokenType);
            token.setEndIndex(currentIndex);
            token.setStartIndex(tokenIndex);
            token.setContent(tokenContent.trim());
            return token;
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return null;
    }

    @Override
    public List<ShellMemcachedQueryPromptItem> initPrompts(ShellMemcachedQueryToken token, float minCorr) {
        if (token == null) {
            return Collections.emptyList();
        }
        String text = token.getContent().toUpperCase(Locale.ROOT);
        List<ShellMemcachedQueryPromptItem> items = new ArrayList<>();
        if (token.isPossibilityKeyword()) {
            for (String keyword : MemcachedCommandRegistry.commandNames()) {
                double corr = TextUtil.clacCorr(keyword.toUpperCase(Locale.ROOT), text);
                if (corr > minCorr) {
                    ShellMemcachedQueryPromptItem item = new ShellMemcachedQueryPromptItem();
                    item.setType((byte) 1);
                    item.setContent(keyword);
                    item.setCorrelation(corr);
                    items.add(item);
                }
            }
        }
        if (token.isPossibilityParam() || token.getContent().startsWith("-")) {
            for (String option : OPTIONS) {
                double corr = TextUtil.clacCorr(option, token.getContent());
                if (corr > minCorr) {
                    ShellMemcachedQueryPromptItem item = new ShellMemcachedQueryPromptItem();
                    item.setType((byte) 2);
                    item.setContent(option);
                    item.setCorrelation(corr);
                    items.add(item);
                }
            }
        }
        items.sort(Comparator.comparingDouble(ShellMemcachedQueryPromptItem::getCorrelation).reversed());
        return items;
    }
}