package cn.oyzh.easyshell.tdengine.object;

import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.object.DBObject;

/**
 * TDengine 数据库信息。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class TdengineDatabase extends DBObject implements DBDatabase {

    public String getCreateTime() {
        return this.getDataString("createTime");
    }

    public void setCreateTime(String createTime) {
        this.putData("createTime", createTime);
    }

    public String getKeep() {
        return this.getDataString("keep");
    }

    public void setKeep(String keep) {
        this.putData("keep", keep);
    }

    public String getDuration() {
        return this.getDataString("duration");
    }

    public void setDuration(String duration) {
        this.putData("duration", duration);
    }

    public String getVgroups() {
        return this.getDataString("vgroups");
    }

    public void setVgroups(String vgroups) {
        this.putData("vgroups", vgroups);
    }

    public String getReplica() {
        return this.getDataString("replica");
    }

    public void setReplica(String replica) {
        this.putData("replica", replica);
    }

    public String getPrecision() {
        return this.getDataString("precision");
    }

    public void setPrecision(String precision) {
        this.putData("precision", precision);
    }

    public String getStatus() {
        return this.getDataString("status");
    }

    public void setStatus(String status) {
        this.putData("status", status);
    }
}
