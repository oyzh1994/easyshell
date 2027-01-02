package cn.oyzh.easyshell.resp.key;

/**
 * RESP 向量搜索结果
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellRespVectorSearchResult {

    /**
     * 成员
     */
    private String member;

    /**
     * 相似度分数
     */
    private Double score;

    /**
     * 属性
     */
    private String attributes;

    /**
     * 构造方法
     */
    public ShellRespVectorSearchResult() {
    }

    /**
     * 构造方法
     *
     * @param member     成员
     * @param score      分数
     * @param attributes 属性
     */
    public ShellRespVectorSearchResult(String member, Double score, String attributes) {
        this.member = member;
        this.score = score;
        this.attributes = attributes;
    }

    /**
     * 获取成员
     *
     * @return 成员
     */
    public String getMember() {
        return member;
    }

    /**
     * 设置成员
     *
     * @param member 成员
     */
    public void setMember(String member) {
        this.member = member;
    }

    /**
     * 获取分数
     *
     * @return 分数
     */
    public Double getScore() {
        return score;
    }

    /**
     * 设置分数
     *
     * @param score 分数
     */
    public void setScore(Double score) {
        this.score = score;
    }

    /**
     * 获取属性
     *
     * @return 属性
     */
    public String getAttributes() {
        return attributes;
    }

    /**
     * 设置属性
     *
     * @param attributes 属性
     */
    public void setAttributes(String attributes) {
        this.attributes = attributes;
    }
}
