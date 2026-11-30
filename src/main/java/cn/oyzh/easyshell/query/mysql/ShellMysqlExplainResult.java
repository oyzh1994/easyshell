package cn.oyzh.easyshell.query.mysql;

/**
 * mysql解释结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMysqlExplainResult extends ShellMysqlQueryResult {

    @Override
    protected boolean prepareMetadata() {
        return false;
    }

    @Override
    protected boolean standardizeValues() {
        return false;
    }

}
