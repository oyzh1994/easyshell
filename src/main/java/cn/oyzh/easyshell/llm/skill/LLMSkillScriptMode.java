package cn.oyzh.easyshell.llm.skill;

/**
 * Skill 脚本执行模式。
 *
 * @author oyzh
 * @since 2026-11-21
 */
public enum LLMSkillScriptMode {

    NONE,

    SAFE,

    UNSAFE;

    /**
     * 从Ordinal
     *
     * @param ordinal 参数
     * @return 处理结果
     */
    public static LLMSkillScriptMode fromOrdinal(Integer ordinal) {
        LLMSkillScriptMode[] values = values();
        return ordinal == null || ordinal < 0 || ordinal >= values.length
                ? NONE
                : values[ordinal];
    }
}
