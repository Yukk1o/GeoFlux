package io.yukk1o.geoflux.geo;

/**
 * 地理坐标点
 * 基于 WGS-84 坐标系的地理坐标点。
 *
 * @param lat 纬度，单位为度，取值范围为 [-90, 90]
 * @param lon 经度，单位为度，取值范围为 [-180, 180]
 * @author Yukk1o
 * @since 2026-12-28
 */
public record GeoPoint(double lat, double lon) {

    /** 最小纬度（度） */
    public static final double MIN_LATITUDE = -90.0;

    /** 最大纬度（度） */
    public static final double MAX_LATITUDE = 90.0;

    /** 最小经度（度） */
    public static final double MIN_LONGITUDE = -180.0;

    /** 最大经度（度） */
    public static final double MAX_LONGITUDE = 180.0;

    public GeoPoint {
        if (!Double.isFinite(lat)
                || lat < MIN_LATITUDE
                || lat > MAX_LATITUDE) {
            throw new IllegalArgumentException("非法纬度: " + lat);
        }

        if (!Double.isFinite(lon)
                || lon < MIN_LONGITUDE
                || lon > MAX_LONGITUDE) {
            throw new IllegalArgumentException("非法经度: " + lon);
        }
    }
}
