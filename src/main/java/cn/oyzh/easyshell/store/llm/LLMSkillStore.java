package cn.oyzh.easyshell.store.llm;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.llm.skill.LLMSkill;
import cn.oyzh.store.jdbc.JdbcStandardStore;

import java.util.List;

/**
 * Agent Skill 存储。
 *
 * @author oyzh
 * @since 2026-11-21
 */
public class LLMSkillStore extends JdbcStandardStore<LLMSkill> {

    public static final LLMSkillStore INSTANCE = new LLMSkillStore();

    /**
     * 查询Enabled
     *
     * @return 结果集合
     */
    public List<LLMSkill> selectEnabled() {
        List<LLMSkill> skills = super.selectList();
        if (skills == null) {
            return List.of();
        }
        return skills.stream().filter(LLMSkill::isEnabled).toList();
    }

    /**
     * 设置Enabled
     *
     * @param skill 参数
     * @param enabled 参数
     * @return 是否满足条件
     */
    public boolean setEnabled(LLMSkill skill, boolean enabled) {
        if (skill == null || skill.getUid() == null) {
            return false;
        }
        skill.setEnabled(enabled);
        return super.update(skill);
    }

    /**
     * 设置ScriptEnabled
     *
     * @param skill 参数
     * @param scriptEnabled scriptEnabled
     * @return 是否满足条件
     */
    public boolean setScriptEnabled(LLMSkill skill, boolean scriptEnabled) {
        if (skill == null || skill.getUid() == null) {
            return false;
        }
        boolean previous = skill.isScriptEnabled();
        skill.setScriptEnabled(scriptEnabled);
        if (super.update(skill)) {
            return true;
        }
        skill.setScriptEnabled(previous);
        return false;
    }

    /**
     * 判断是否名称Exists
     *
     * @param name 名称
     * @param excludeUid excludeUid
     * @return 是否满足条件
     */
    public boolean nameExists(String name, String excludeUid) {
        if (StringUtil.isBlank(name)) {
            return false;
        }
        List<LLMSkill> skills = super.selectList();
        if (skills == null) {
            return false;
        }
        return skills.stream()
                .filter(skill -> skill != null)
                .filter(skill -> excludeUid == null || !excludeUid.equals(skill.getUid()))
                .anyMatch(skill -> name.trim().equalsIgnoreCase(skill.getName()));
    }

    @Override
    protected Class<LLMSkill> modelClass() {
        return LLMSkill.class;
    }
}
