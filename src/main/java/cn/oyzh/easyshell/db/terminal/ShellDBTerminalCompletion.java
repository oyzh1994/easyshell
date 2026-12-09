package cn.oyzh.easyshell.db.terminal;

import cn.oyzh.fx.db.query.DBQueryPromptItem;
import cn.oyzh.fx.db.query.DBSqlQueryPromptCategory;
import cn.oyzh.fx.db.query.DBSqlQueryToken;
import cn.oyzh.fx.db.query.DBSqlQueryTokenAnalyzer;

import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * 数据库终端 Tab 补全的纯逻辑部分。
 * <p>
 * 候选必须以前缀方式匹配当前输入（与终端行为一致），再用查询页解析器的相关度与 SQL
 * 上下文加权挑出最接近的一个写回输入行，不弹候选窗。
 * 候选范围只有关键字、库（模式）、视图、表四类，函数/过程/事件/序列暂不参与。
 *
 * @author oyzh
 * @since 2026-12-09
 */
public final class ShellDBTerminalCompletion
        extends DBSqlQueryTokenAnalyzer<DBQueryPromptItem, DBSqlQueryToken> {

    /**
     * 前缀匹配后的最低相关度，仅作为安全门槛；前缀匹配本身已经保证候选以输入开头
     */
    private static final double MIN_SCORE = 0.75;

    /**
     * 短输入时关键字不参与竞争，优先补库/视图/表
     */
    private static final int KEYWORD_MIN_LENGTH = 3;

    /**
     * 单例，仅用于调用父类的受保护评分方法
     */
    private static final ShellDBTerminalCompletion INSTANCE = new ShellDBTerminalCompletion();

    /**
     * 补全候选
     *
     * @param value    候选文本
     * @param category 候选分类
     */
    public record Candidate(String value, DBSqlQueryPromptCategory category) {
    }

    @Override
    protected DBSqlQueryToken createToken() {
        return new DBSqlQueryToken();
    }

    @Override
    protected DBQueryPromptItem createPromptItem() {
        return new DBQueryPromptItem();
    }

    /**
     * 终端只借用词元解析与评分，不构建弹窗候选列表
     */
    @Override
    public List<DBQueryPromptItem> initPrompts(DBSqlQueryToken token, float minCorr) {
        return List.of();
    }

    /**
     * 无 SQL 上下文时不给关键字额外加分，避免单个字母被 TRUE 之类的关键字抢走
     */
    @Override
    protected double contextBoost(String context, DBSqlQueryPromptCategory category) {
        if (context == null) {
            return 0;
        }
        return super.contextBoost(context, category);
    }

    /**
     * 解析光标位置的词元，沿用查询页的词元边界规则
     *
     * @param input 当前输入行
     * @param caret 光标在输入行中的相对位置
     * @return 词元
     */
    public static DBSqlQueryToken token(String input, int caret) {
        String text = input == null ? "" : input;
        int index = Math.max(0, Math.min(caret, text.length()));
        return INSTANCE.currentToken(text, index);
    }

    /**
     * 选出以输入为开头且最接近的候选。
     * <p>
     * 与终端行为一致：候选必须以 typed 为前缀（忽略大小写，便于 se → SELECT），
     * 仅包含输入片段、子序列相似但开头不同的对象一律不参与，避免 se 被补成 test2_clone_79f9b。
     *
     * @param typed      当前词元
     * @param context    SQL 上下文
     * @param candidates 候选集合
     * @return 最接近的候选文本，无合适候选时返回 null
     */
    public static String best(String typed, String context, Collection<Candidate> candidates) {
        if (typed == null || typed.isBlank() || candidates == null || candidates.isEmpty()) {
            return null;
        }
        String prefix = typed.toUpperCase(Locale.ROOT);
        // 先按前缀过滤，短输入时对象优先的规则也只看前缀匹配的候选
        List<Candidate> matched = candidates.stream()
                .filter(item -> item != null && item.value() != null && !item.value().isBlank())
                .filter(item -> item.value().toUpperCase(Locale.ROOT).startsWith(prefix))
                .toList();
        boolean shortInput = typed.length() < KEYWORD_MIN_LENGTH;
        boolean hasObject = matched.stream()
                .anyMatch(item -> item.category() != DBSqlQueryPromptCategory.KEYWORD);
        Candidate best = null;
        double bestScore = MIN_SCORE;
        for (Candidate candidate : matched) {
            if (shortInput && hasObject && candidate.category() == DBSqlQueryPromptCategory.KEYWORD) {
                continue;
            }
            double correlation = INSTANCE.correlation(candidate.value(), typed);
            if (correlation <= 0) {
                continue;
            }
            double score = correlation + INSTANCE.contextBoost(context, candidate.category());
            if (score > bestScore
                    || (score == bestScore && best != null && candidate.value().compareTo(best.value()) < 0)) {
                best = candidate;
                bestScore = score;
            }
        }
        return best == null ? null : best.value();
    }

    /**
     * 计算词元在完整输入行中的结束位置，支持光标位于词元中间时整词替换
     *
     * @param input 输入行
     * @param start 词元起始位置
     * @return 词元结束位置
     */
    public static int tokenEnd(String input, int start) {
        int end = Math.max(0, Math.min(start, input.length()));
        while (end < input.length() && !separator(input.charAt(end))) {
            end++;
        }
        return end;
    }

    /**
     * 是否 SQL 词元分隔符，与查询页解析器保持一致
     *
     * @param c 字符
     * @return 结果
     */
    private static boolean separator(char c) {
        return Character.isWhitespace(c)
                || c == '.' || c == ',' || c == '`' || c == '"'
                || c == '(' || c == ')' || c == '[' || c == ']'
                || c == ';' || c == '=' || c == '+' || c == '-' || c == '*'
                || c == '/' || c == '%' || c == '<' || c == '>' || c == '|';
    }

    /**
     * 用候选文本替换输入行中的词元
     *
     * @param input       输入行
     * @param start       起始位置
     * @param end         结束位置
     * @param replacement 候选文本
     * @return 替换后的输入行
     */
    public static String replace(String input, int start, int end, String replacement) {
        return input.substring(0, start) + replacement + input.substring(Math.max(start, end));
    }
}
