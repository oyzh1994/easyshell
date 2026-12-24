package cn.oyzh.easyshell.query.tdsql;

/**
 * tdsql解释结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellTdsqlExplainResult extends ShellTdsqlQueryResult {

    @Override
    protected boolean prepareMetadata() {
        return false;
    }

    @Override
    protected boolean standardizeValues() {
        return false;
    }

}
