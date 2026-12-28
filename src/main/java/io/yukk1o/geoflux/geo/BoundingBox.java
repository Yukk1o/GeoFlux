package io.yukk1o.geoflux.geo;

/**
 * 地理包围盒，用于描述由经纬度上下界确定的矩形区域
 * <p>
 * 支持动态扩展、坐标包含判断及区域相交判断
 *
 * @author Yukk1o
 * @since 2026-12-28
 */
public final class BoundingBox {

    private double minLat = Double.POSITIVE_INFINITY;
    private double maxLat = Double.NEGATIVE_INFINITY;
    private double minLon = Double.POSITIVE_INFINITY;
    private double maxLon = Double.NEGATIVE_INFINITY;

    /**
     * 根据两个坐标点创建包围盒
     *
     * @param first  第一个坐标点
     * @param second 第二个坐标点
     * @return 包含两个坐标点的最小包围盒
     */
    public static BoundingBox of(GeoPoint first, GeoPoint second) {
        BoundingBox box = new BoundingBox();

        box.extend(first);
        box.extend(second);

        return box;
    }

    /**
     * 根据两组经纬度创建包围盒
     *
     * @param lat1 第一个坐标点的纬度
     * @param lon1 第一个坐标点的经度
     * @param lat2 第二个坐标点的纬度
     * @param lon2 第二个坐标点的经度
     * @return 包含两个坐标点的最小包围盒
     */
    public static BoundingBox of(double lat1, double lon1,
                                 double lat2, double lon2) {
        return of(new GeoPoint(lat1, lon1),
                new GeoPoint(lat2, lon2));
    }

    /**
     * 判断包围盒是否为空
     *
     * @return 包围盒为空时返回 {@code true}
     */
    public boolean isEmpty() {
        return minLat > maxLat || minLon > maxLon;
    }

    /**
     * 扩展包围盒，使其包含指定坐标
     *
     * @param point 地理坐标点
     */
    public void extend(GeoPoint point) {
        double lat = point.lat();
        double lon = point.lon();

        minLat = Math.min(minLat, lat);
        maxLat = Math.max(maxLat, lat);
        minLon = Math.min(minLon, lon);
        maxLon = Math.max(maxLon, lon);
    }

    /**
     * 判断包围盒是否包含指定坐标，包括边界
     *
     * @param point 地理坐标点
     * @return 包含指定坐标时返回 {@code true}
     */
    public boolean contains(GeoPoint point) {
        double lat = point.lat();
        double lon = point.lon();

        return lat >= minLat && lat <= maxLat
                && lon >= minLon && lon <= maxLon;
    }

    /**
     * 判断两个包围盒是否相交，包括边界接触
     *
     * @param other 待判断的包围盒
     * @return 两个包围盒相交时返回 {@code true}
     */
    public boolean intersects(BoundingBox other) {
        return this.minLat <= other.maxLat
                && this.maxLat >= other.minLat
                && this.minLon <= other.maxLon
                && this.maxLon >= other.minLon;
    }

    /**
     * 获取包围盒的中心点
     *
     * @return 包围盒中心点的地理坐标
     * @throws IllegalStateException 包围盒为空时抛出
     */
    public GeoPoint center() {
        if (isEmpty()) {
            throw new IllegalStateException("空包围盒无中心点");
        }
        return new GeoPoint((minLat + maxLat) / 2, (minLon + maxLon) / 2);
    }

    /**
     * 获取包围盒的最小纬度
     *
     * @return 最小纬度，单位为度
     */
    public double minLat() {
        return minLat;
    }

    /**
     * 获取包围盒的最大纬度
     *
     * @return 最大纬度，单位为度
     */
    public double maxLat() {
        return maxLat;
    }

    /**
     * 获取包围盒的最小经度
     *
     * @return 最小经度，单位为度
     */
    public double minLon() {
        return minLon;
    }

    /**
     * 获取包围盒的最大经度
     *
     * @return 最大经度，单位为度
     */
    public double maxLon() {
        return maxLon;
    }
}
