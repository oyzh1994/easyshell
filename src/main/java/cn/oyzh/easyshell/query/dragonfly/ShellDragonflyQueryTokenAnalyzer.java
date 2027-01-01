package cn.oyzh.easyshell.query.dragonfly;

import cn.oyzh.common.log.JulLog;

import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.ArrayUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.util.TextUtil;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

/**
 * dragonfly查询token解析器
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyQueryTokenAnalyzer extends DBQueryTokenAnalyzer<ShellDragonflyQueryPromptItem, ShellDragonflyQueryToken> {

    public static final ShellDragonflyQueryTokenAnalyzer INSTANCE = new ShellDragonflyQueryTokenAnalyzer();

    @Override
    public ShellDragonflyQueryToken currentToken(String input, int currentIndex) {
        try {
            if (StringUtil.isEmpty(input)) {
                return null;
            }
            if (currentIndex <= 0) {
                return null;
            }
            if (currentIndex > input.length()) {
                return null;
            }
            ShellDragonflyQueryToken token = new ShellDragonflyQueryToken();
            // 截取字符串
            String content = input.substring(0, currentIndex);
            // 当前位置
            int tokenIndex = 0;
            Character tokenType = null;
            if (content.contains(" ") || content.contains("-")) {
                char[] chars = ArrayUtil.reverse(content.toCharArray());
                for (int i = 0; i < chars.length; i++) {
                    char c = chars[i];
                    // 遇到换行符则停止
                    if (c == '\n') {
                        return null;
                    }
                    // 寻找操作符1
                    if (c == ' ') {
                        tokenType = c;
                        tokenIndex = chars.length - i;
                        break;
                    }
                }
            }
            String tokenContent = content.substring(tokenIndex);
            token.setInput(input);
            token.setToken(tokenType);
            token.setEndIndex(currentIndex);
            token.setStartIndex(tokenIndex);
            token.setContent(tokenContent.trim());
            return token;
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyQueryTokenAnalyzer.", ex);
        }
        return null;
    }

    @Override
    public List<ShellDragonflyQueryPromptItem> initPrompts(ShellDragonflyQueryToken token, float minCorr) {
        if (token == null) {
            return Collections.emptyList();
        }
        // 当前提示词
        String text = token.getContent().toUpperCase(Locale.ROOT);
        // 提示词列表
        final List<ShellDragonflyQueryPromptItem> items = new CopyOnWriteArrayList<>();
        // 任务列表
        List<Runnable> tasks = new ArrayList<>();
        // 关键字
        if (token.isPossibilityKeyword()) {
            tasks.add(() -> ShellDragonflyQueryUtil.getKeywords().parallelStream().forEach(keyword -> {
                // 计算相关度
                double corr = TextUtil.clacCorr(keyword, text);
                if (corr > minCorr) {
                    ShellDragonflyQueryPromptItem item = new ShellDragonflyQueryPromptItem();
                    item.setType((byte) 1);
                    item.setContent(keyword);
                    item.setCorrelation(corr);
                    items.add(item);
                }
            }));
        }
        // 参数
        if (token.isPossibilityParam()) {
            tasks.add(() -> ShellDragonflyQueryUtil.getParams().parallelStream().forEach(param -> {
                // 计算相关度
                double corr = TextUtil.clacCorr(param, text);
                if (corr > minCorr) {
                    ShellDragonflyQueryPromptItem item = new ShellDragonflyQueryPromptItem();
                    item.setType((byte) 2);
                    item.setContent(param);
                    item.setCorrelation(corr);
                    items.add(item);
                }
            }));
        }
        // 键
        if (token.isPossibilityKey()) {
            tasks.add(() -> ShellDragonflyQueryUtil.getKeys().parallelStream().forEach(key -> {
                // 计算相关度
                double corr = TextUtil.clacCorr(key, text);
                if (corr > minCorr || StringUtil.isBlank(text)) {
                    ShellDragonflyQueryPromptItem item = new ShellDragonflyQueryPromptItem();
                    item.setType((byte) 3);
                    item.setContent(key);
                    item.setCorrelation(corr);
                    items.add(item);
                }
            }));
        }
        // 执行任务
        ThreadUtil.submit(tasks);
        // 根据相关度排序
        return items.parallelStream()
                .sorted(Comparator.comparingDouble(ShellDragonflyQueryPromptItem::getCorrelation))
                .collect(Collectors.toList())
                .reversed();
    }

}
