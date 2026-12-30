package cn.oyzh.easyshell.iris.generator.procedure;

import java.util.ArrayList;
import java.util.List;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.iris.ShellIrisHelper;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBProcedureCreateSqlGenerator;
import cn.oyzh.fx.db.routine.DBRoutine;
import cn.oyzh.fx.db.routine.DBRoutineParam;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.easyshell.iris.object.IrisRoutineParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.routine.DBProcedure;

/**
 * InterSystems IRIS存储过程创建SQL生成器
 *
 * @author oyzh
 * @since 2026-12-30
 */

public class IrisProcedureCreateSqlGenerator extends DBProcedureCreateSqlGenerator {

    public IrisProcedureCreateSqlGenerator() {
        super(DBDialect.IRIS);
    }

    @Override
    protected void generateInner(DBProcedureCreateParam<?> param) {
        DBProcedure routine = (DBProcedure) param.getProcedure();
        String name = StringUtil.blankToDefault(routine.getName(), param.getProcedureName());
        String original = routine.isNameChanged() ? routine.originalName() : null;
        String schema = StringUtil.isNotBlank(param.getSchema()) ? param.getSchema() : routine.getSchema();
        buildRoutine(routine, true, schema, name, original);
    }

    private void buildRoutine(DBRoutine routine, boolean procedure, String schema,
                              String name, String originalName) {
        String fullName = ShellIrisHelper.qualify(schema, name);
        StringBuilder sb = new StringBuilder("CREATE OR REPLACE ");
        sb.append(procedure ? "PROCEDURE " : "FUNCTION ").append(fullName).append(" (\n");
        List<String> params = new ArrayList<>();
        if (routine.getParams() != null) {
            for (Object obj : routine.getParams()) {
                if (!(obj instanceof DBRoutineParam p)) {
                    continue;
                }
                if (p.isDeleted() || p.isReturnParam() || (p.getPosition() != null && p.getPosition() == 0)) {
                    continue;
                }
                if (procedure) {
                    params.add("    " + ShellIrisHelper.routineParamSql(p));
                } else {
                    params.add("    " + p.getName().replace("\"", "") + " " + ShellIrisHelper.routineType(p));
                }
            }
        }
        sb.append(String.join(",\n", params)).append("\n)");
        if (!procedure) {
            DBRoutineParam ret = null;
            if (routine instanceof DBFunction fn) {
                ret = fn.getReturnParam();
            }
            if (ret == null) {
                ret = new IrisRoutineParam();
                ret.setType("INTEGER");
            }
            sb.append(" RETURNS ").append(ShellIrisHelper.routineType(ret));
        }
        sb.append("\n").append(ShellIrisHelper.normalizeRoutineBody(routine.getDefinition(), true));
        if (StringUtil.isNotBlank(originalName) && !StringUtil.equalsIgnoreCase(originalName, name)) {
            this.sqlList.add("DROP " + (procedure ? "PROCEDURE" : "FUNCTION") + " IF EXISTS " + ShellIrisHelper.qualify(schema, originalName));
            this.sqlList.add(sb.toString());
        } else {
            this.sqlList.add(sb.toString());
        }
    }
}
