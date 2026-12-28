package cn.oyzh.easyshell.query.etcd;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.ArrayUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.util.TextUtil;
import cn.oyzh.easyshell.terminal.etcd.EtcdCommandRegistry;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * etcd查询token解析器
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdQueryTokenAnalyzer extends DBQueryTokenAnalyzer<ShellEtcdQueryPromptItem, ShellEtcdQueryToken> {

    /**
     * 单例
     */
    public static final ShellEtcdQueryTokenAnalyzer INSTANCE = new ShellEtcdQueryTokenAnalyzer();

    /**
     * 可用参数提示
     */
    public static final List<String> OPTIONS = List.of(
            "--prefix", "-p", "--keys-only", "-k", "--limit", "--ttl", "-t", "--lease"
    );

    @Override
    public ShellEtcdQueryToken currentToken(String input, int currentIndex) {
        try {
            if (StringUtil.isEmpty(input) || currentIndex <= 0 || currentIndex > input.length()) {
                return null;
            }
            ShellEtcdQueryToken token = new ShellEtcdQueryToken();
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
            JulLog.error("Exception caught", ex);
        }
        return null;
    }

    @Override
    public List<ShellEtcdQueryPromptItem> initPrompts(ShellEtcdQueryToken token, float minCorr) {
        if (token == null) {
            return Collections.emptyList();
        }
        String text = token.getContent().toUpperCase(Locale.ROOT);
        List<ShellEtcdQueryPromptItem> items = new ArrayList<>();
        if (token.isPossibilityKeyword()) {
            for (String keyword : EtcdCommandRegistry.commandNames()) {
                double corr = TextUtil.clacCorr(keyword.toUpperCase(Locale.ROOT), text);
                if (corr > minCorr) {
                    ShellEtcdQueryPromptItem item = new ShellEtcdQueryPromptItem();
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
                    ShellEtcdQueryPromptItem item = new ShellEtcdQueryPromptItem();
                    item.setType((byte) 2);
                    item.setContent(option);
                    item.setCorrelation(corr);
                    items.add(item);
                }
            }
        }
        items.sort(Comparator.comparingDouble(ShellEtcdQueryPromptItem::getCorrelation).reversed());
        return items;
    }
}