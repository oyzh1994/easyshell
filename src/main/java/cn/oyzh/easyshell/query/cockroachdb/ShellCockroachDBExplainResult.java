package cn.oyzh.easyshell.query.cockroachdb;

/**
 * CockroachDB解释结果
 * <p>
 * CockroachDB通过{@code EXPLAIN (FORMAT TEXT) <sql>}输出执行计划，
 * 每行计划文本对应结果集的一条记录（字段名一般为QUERY PLAN），
 * 此处按行映射为字段与记录，保持解释结果界面的表格展示方式。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellCockroachDBExplainResult extends ShellCockroachDBQueryResult {

    @Override
    protected boolean prepareMetadata() {
        return false;
    }

}
