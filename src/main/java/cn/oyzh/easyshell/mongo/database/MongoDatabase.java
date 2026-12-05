package cn.oyzh.easyshell.mongo.database;

/**
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class MongoDatabase {

    private String name;

    private Double sizeOnDisk;

    /**
     * 获取名称
     *
     * @return 获取到的名称
     */
    public String getName() {
        return name;
    }

    /**
     * 设置名称
     *
     * @param name 名称
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * 获取大小OnDisk
     *
     * @return 获取到的大小OnDisk
     */
    public Double getSizeOnDisk() {
        return sizeOnDisk;
    }

    /**
     * 设置大小OnDisk
     *
     * @param sizeOnDisk 大小OnDisk
     */
    public void setSizeOnDisk(Double sizeOnDisk) {
        this.sizeOnDisk = sizeOnDisk;
    }
}
