package cn.oyzh.easyshell.resp;

import java.util.Objects;

/**
 * RESP 地理坐标
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellRespGeoCoordinate {

    private final Double longitude;
    private final Double latitude;

    public ShellRespGeoCoordinate(Double longitude, Double latitude) {
        this.longitude = longitude;
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public Double getLatitude() {
        return latitude;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ShellRespGeoCoordinate that
                && Objects.equals(longitude, that.longitude)
                && Objects.equals(latitude, that.latitude);
    }

    @Override
    public int hashCode() {
        return Objects.hash(longitude, latitude);
    }

    @Override
    public String toString() {
        return longitude + "," + latitude;
    }
}
