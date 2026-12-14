package cn.oyzh.easyshell.dameng.object;

import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.common.object.ObjectCopier;
import org.xbill.DNS.dnssec.R;

/**
 * 达梦存储过程
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class DamengProcedure extends DamengRoutine implements DBProcedure, ObjectCopier<DamengProcedure> {

    @Override
    public void copy(DamengProcedure procedure) {
        super.copyRoutine(procedure);
    }
}
