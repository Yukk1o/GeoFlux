package io.yukk1o.geoflux.geo;

/**
 * 以球心为原点、赤道面为 XY 平面的三维笛卡尔坐标
 *
 * @param x X 轴坐标，正方向指向赤道与本初子午线的交点，单位为米
 * @param y Y 轴坐标，正方向指向赤道与东经 90° 经线的交点，单位为米
 * @param z Z 轴坐标，正方向指向北极，单位为米
 */
record Point3D(double x, double y, double z) {
}
