package io.yukk1o.geoflux.geo;

/**
 * 地理坐标相关的数学计算工具
 *
 * @author Yukk1o
 * @since 2026-12-28
 */
public final class GeoMath {

    /**
     * 地球平均半径，单位为米
     */
    public static final double EARTH_RADIUS_METERS = 6_371_008.8;

    private GeoMath() {
    }

    /**
     * 将地理坐标转换为以地心为原点的三维笛卡尔坐标
     *
     * <p>通过两次三角函数分解计算三维坐标</p>
     * <ol>
     *     <li>根据纬度，将地球半径分解为 Z 轴高度和赤道面上的投影长度</li>
     *     <li>根据经度，将赤道面上的投影分解为 X 轴和 Y 轴分量</li>
     * </ol>
     *
     * @param point 地理坐标
     * @return 以地心为原点的三维坐标，单位为米
     */
    static Point3D toCartesian(GeoPoint point) {
        // 将经纬度转换为弧度
        double lat = Math.toRadians(point.lat());
        double lon = Math.toRadians(point.lon());

        // 根据纬度计算高度和赤道面上的投影长度
        double z = EARTH_RADIUS_METERS * Math.sin(lat);
        double r = EARTH_RADIUS_METERS * Math.cos(lat);

        // 根据经度将水平投影分解为 X 轴和 Y 轴分量
        double x = r * Math.cos(lon);
        double y = r * Math.sin(lon);

        return new Point3D(x, y, z);
    }

    /**
     * 计算球面上两点之间的弦长
     *
     * @param from 起点
     * @param to   终点
     * @return 两点之间的直线距离，单位为米
     */
    public static double chordDistance(GeoPoint from, GeoPoint to) {
        Point3D from3D = toCartesian(from);
        Point3D to3D = toCartesian(to);

        double dx = to3D.x() - from3D.x();
        double dy = to3D.y() - from3D.y();
        double dz = to3D.z() - from3D.z();
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /**
     * 通过弦长计算两点之间的球面距离
     *
     * <p>利用球心与两点构成的等腰三角形，
     * 根据弦长和地球半径反求球心角，进而计算弧长</p>
     *
     * @param from 起点
     * @param to   终点
     * @return 两点之间的短弧长度，单位为米
     */
    public static double arcDistanceViaChord(GeoPoint from, GeoPoint to) {
        // 计算两点之间的弦长
        double chord = chordDistance(from, to);

        // 计算半个球心角的正弦值
        double sinHalfTheta = chord / (2 * EARTH_RADIUS_METERS);

        // 避免浮点误差导致反正弦函数的参数越界
        sinHalfTheta = Math.clamp(sinHalfTheta, 0.0, 1.0);

        // 反求球心角
        double theta = 2 * Math.asin(sinHalfTheta);

        // 根据球心角计算弧长
        return EARTH_RADIUS_METERS * theta;
    }

    /**
     * 使用 Haversine 公式计算两点之间的球面距离
     *
     * @param from 起点
     * @param to   终点
     * @return 两点之间的球面距离，单位为米
     */
    public static double haversine(GeoPoint from, GeoPoint to) {
        double lat1 = Math.toRadians(from.lat());
        double lat2 = Math.toRadians(to.lat());
        double deltaLat = Math.toRadians(to.lat() - from.lat());
        double deltaLon = Math.toRadians(to.lon() - from.lon());

        double sinHalfLat = Math.sin(deltaLat / 2);
        double sinHalfLon = Math.sin(deltaLon / 2);
        double latTerm = sinHalfLat * sinHalfLat;
        double lonTerm = Math.cos(lat1) * Math.cos(lat2) * sinHalfLon * sinHalfLon;

        double a = Math.clamp(latTerm + lonTerm, 0.0, 1.0);
        double theta = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return EARTH_RADIUS_METERS * theta;
    }

    /**
     * 计算从起点指向终点的初始方位角
     *
     * <p>即两点之间的大圆短弧在起点处，沿行驶方向的
     * 切线与当地正北方向之间的顺时针夹角</p>
     *
     * @param from 起点
     * @param to   终点
     * @return 以正北方向为 0°，顺时针旋转的角度，范围为 [0, 360)
     * @throws IllegalArgumentException 两点重合或互为对跖点时抛出
     */
    public static double bearing(GeoPoint from, GeoPoint to) {
        double lat1 = Math.toRadians(from.lat());
        double lat2 = Math.toRadians(to.lat());
        double deltaLon = Math.toRadians(to.lon() - from.lon());

        // 计算东向分量
        double east = Math.sin(deltaLon) * Math.cos(lat2);

        // 计算北向分量
        double north = Math.cos(lat1) * Math.sin(lat2)
                - Math.sin(lat1) * Math.cos(lat2) * Math.cos(deltaLon);

        // 两点重合或互为对跖点时无法确定唯一方向
        if (Math.hypot(east, north) < 1e-15) {
            throw new IllegalArgumentException("无法确定两点之间的方位角");
        }

        // 求方位角并转换为角度
        double angle = Math.toDegrees(Math.atan2(east, north));

        // 将角度归一化至 [0, 360)
        return (angle + 360) % 360;
    }

    /**
     * 计算从起点到达终点时的最终方位角
     *
     * @param from 起点
     * @param to   终点
     * @return 最终方位角，范围为 [0, 360)
     * @throws IllegalArgumentException 两点重合或互为对跖点时抛出
     */
    public static double finalBearing(GeoPoint from, GeoPoint to) {
        // 在终点回望起点，将方向反转 180° 得到沿原路径到达时的切线方向
        return (bearing(to, from) + 180) % 360;
    }

    /**
     * 计算两段路径之间的转向角
     *
     * @param from 起点
     * @param via  转向点
     * @param to   终点
     * @return 转向角，范围为 [-180, 180)，正值表示右转，负值表示左转
     * @throws IllegalArgumentException 任一路段的两端重合或互为对跖点时抛出
     */
    public static double turnAngle(GeoPoint from, GeoPoint via, GeoPoint to) {
        double incoming = finalBearing(from, via);
        double outgoing = bearing(via, to);

        // 取较小的有符号转角，掉头统一返回 -180°
        return (outgoing - incoming + 540) % 360 - 180;
    }
}
