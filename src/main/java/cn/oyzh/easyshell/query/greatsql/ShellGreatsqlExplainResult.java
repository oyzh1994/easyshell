package cn.oyzh.easyshell.query.greatsql;

/**
 * greatsql解释结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellGreatsqlExplainResult extends ShellGreatsqlQueryResult {

    @Override
    protected boolean prepareMetadata() {
        return false;
    }

    @Override
    protected boolean standardizeValues() {
        return false;
    }

}
