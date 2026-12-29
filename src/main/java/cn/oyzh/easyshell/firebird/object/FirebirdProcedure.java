package cn.oyzh.easyshell.firebird.object;

import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.common.object.ObjectCopier;
import org.xbill.DNS.dnssec.R;

/**
 * 达梦存储过程
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class FirebirdProcedure extends FirebirdRoutine implements DBProcedure, ObjectCopier<FirebirdProcedure> {

    @Override
    public void copy(FirebirdProcedure procedure) {
        super.copyRoutine(procedure);
    }
}
