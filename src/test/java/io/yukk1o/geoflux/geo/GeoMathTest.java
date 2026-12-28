package io.yukk1o.geoflux.geo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static io.yukk1o.geoflux.geo.GeoMath.EARTH_RADIUS_METERS;
import static org.junit.jupiter.api.Assertions.*;

/**
 * 地理坐标转换、球面距离与方向计算测试
 */
class GeoMathTest {

    private static final double TOLERANCE_METERS = 1e-6;
    private static final double TOLERANCE_DEGREES = 1e-8;

    @Nested
    @DisplayName("地理坐标转三维笛卡尔坐标")
    class CartesianConversion {

        @ParameterizedTest
        @DisplayName("赤道上的四个基准点和南北极应落在对应的坐标轴上")
        @CsvSource(textBlock = """
                # lat,  lon, x/R, y/R, z/R
                    0,    0,   1,   0,   0
                    0,   90,   0,   1,   0
                    0,  -90,   0,  -1,   0
                    0,  180,  -1,   0,   0
                    0, -180,  -1,   0,   0
                   90,   37,   0,   0,   1
                  -90, -122,   0,   0,  -1
                """)
        void shouldMapReferencePointsToAxes(
                double lat, double lon, double x, double y, double z) {
            Point3D point = GeoMath.toCartesian(new GeoPoint(lat, lon));

            assertCoordinates(point, x * EARTH_RADIUS_METERS,
                    y * EARTH_RADIUS_METERS, z * EARTH_RADIUS_METERS);
        }

        @Test
        @DisplayName("北纬 30° 东经 60° 的水平投影和高度应符合剖面图")
        void shouldResolveCoordinatesFromLatitudeAndLongitude() {
            Point3D point = GeoMath.toCartesian(new GeoPoint(30, 60));

            // 水平投影长为 √3R / 2，沿 X、Y 轴分解后分别为 √3R / 4 和 3R / 4
            double radius = EARTH_RADIUS_METERS;
            assertCoordinates(point, Math.sqrt(3) * radius / 4, 3 * radius / 4, radius / 2);
        }

        private void assertCoordinates(Point3D point, double x, double y, double z) {
            assertAll(
                    () -> assertEquals(x, point.x(), TOLERANCE_METERS, "X 分量"),
                    () -> assertEquals(y, point.y(), TOLERANCE_METERS, "Y 分量"),
                    () -> assertEquals(z, point.z(), TOLERANCE_METERS, "Z 分量")
            );
        }
    }

    @Nested
    @DisplayName("弦长")
    class ChordDistance {

        @Test
        @DisplayName("球心角为 60° 时弦长应等于半径")
        void shouldEqualRadiusForEquilateralTriangle() {
            GeoPoint from = new GeoPoint(-30, 23);
            GeoPoint to = new GeoPoint(30, 23);

            assertEquals(EARTH_RADIUS_METERS, GeoMath.chordDistance(from, to), TOLERANCE_METERS);
        }

        @Test
        @DisplayName("两条半径垂直时弦长应为半径的根号二倍")
        void shouldCalculateChordForRightAngle() {
            GeoPoint from = new GeoPoint(0, 0);
            GeoPoint to = new GeoPoint(0, 90);

            double expected = Math.sqrt(2) * EARTH_RADIUS_METERS;
            assertEquals(expected, GeoMath.chordDistance(from, to), TOLERANCE_METERS);
        }

        @Test
        @DisplayName("南北极之间的弦长应等于直径")
        void shouldEqualDiameterBetweenPoles() {
            GeoPoint north = new GeoPoint(90, 0);
            GeoPoint south = new GeoPoint(-90, 0);

            assertEquals(2 * EARTH_RADIUS_METERS, GeoMath.chordDistance(north, south), TOLERANCE_METERS);
        }
    }

    @Nested
    @DisplayName("由弦长计算球面距离")
    class ArcDistanceViaChord {

        @ParameterizedTest
        @DisplayName("赤道上的弧长应等于半径乘以球心角的弧度值")
        @ValueSource(doubles = {0.000001, 30, 90, 120, 180})
        void shouldCalculateArcAlongEquator(double degrees) {
            GeoPoint from = new GeoPoint(0, 0);
            GeoPoint to = new GeoPoint(0, degrees);

            double expected = EARTH_RADIUS_METERS * Math.toRadians(degrees);
            assertEquals(expected, GeoMath.arcDistanceViaChord(from, to), TOLERANCE_METERS);
        }

        @Test
        @DisplayName("跨越 180° 经线时应取短弧")
        void shouldChooseShortArcAcrossAntimeridian() {
            GeoPoint from = new GeoPoint(0, 179.9);
            GeoPoint to = new GeoPoint(0, -179.9);

            double expected = EARTH_RADIUS_METERS * Math.toRadians(0.2);
            assertEquals(expected, GeoMath.arcDistanceViaChord(from, to), TOLERANCE_METERS);
        }
    }

    @Nested
    @DisplayName("Haversine 球面距离")
    class Haversine {

        @ParameterizedTest
        @DisplayName("同一经线上的球心角应等于纬度差的绝对值")
        @CsvSource(textBlock = """
                # lat1, lat2, degrees
                    60,   20,      40
                   -60,  -20,      40
                   -30,   60,      90
                   -90,   90,     180
                """)
        void shouldCalculateDistanceAlongMeridian(double lat1, double lat2, double degrees) {
            GeoPoint from = new GeoPoint(lat1, 113);
            GeoPoint to = new GeoPoint(lat2, 113);

            double expected = EARTH_RADIUS_METERS * Math.toRadians(degrees);
            assertEquals(expected, GeoMath.haversine(from, to), TOLERANCE_METERS);
        }

        @Test
        @DisplayName("赤道上相距约 11 厘米的两点应保留距离精度")
        void shouldPreserveSubMeterDistance() {
            GeoPoint from = new GeoPoint(0, 0);
            GeoPoint to = new GeoPoint(0, 0.000001);

            double expected = EARTH_RADIUS_METERS * Math.toRadians(0.000001);
            assertEquals(expected, GeoMath.haversine(from, to), TOLERANCE_METERS);
        }
    }

    @Nested
    @DisplayName("距离计算的一致性")
    class DistanceConsistency {

        @ParameterizedTest
        @DisplayName("同一地理位置的弦长和弧长均应为零")
        @CsvSource(textBlock = """
                # lat,   lon1,   lon2
                 23.1,  113.3,  113.3
                 45.0, -180.0,  180.0
                 90.0,   22.0, -159.0
                -90.0,    0.0,   90.0
                """)
        void shouldReturnZeroForSameLocation(double lat, double lon1, double lon2) {
            GeoPoint from = new GeoPoint(lat, lon1);
            GeoPoint to = new GeoPoint(lat, lon2);

            assertAll(
                    () -> assertEquals(0, GeoMath.chordDistance(from, to), TOLERANCE_METERS),
                    () -> assertEquals(0, GeoMath.arcDistanceViaChord(from, to), TOLERANCE_METERS),
                    () -> assertEquals(0, GeoMath.haversine(from, to), TOLERANCE_METERS)
            );
        }

        // 参考弧长用单位向量的夹角 atan2(|u × v|, u · v) 乘以 6 371 008.8 米得到
        @ParameterizedTest
        @DisplayName("两种算法在经纬度同时变化或跨越 180° 经线时均应符合参考弧长")
        @CsvSource(textBlock = """
                #    lat1,     lon1,     lat2,      lon2,  expectedMeters
                  23.1291, 113.2644,  23.1301,  113.2654,      151.065731
                  23.1291, 113.2644,  51.5074,   -0.1278,  9496095.859826
                 -33.8688, 151.2093,  40.7128,  -74.0060, 15988777.591649
                  75.0000, 179.9000,  75.0000, -179.9000,     5755.878171
                """)
        void shouldMatchReferenceArcLength(
                double lat1, double lon1, double lat2, double lon2, double expectedMeters) {
            GeoPoint from = new GeoPoint(lat1, lon1);
            GeoPoint to = new GeoPoint(lat2, lon2);

            assertAll(
                    () -> assertEquals(expectedMeters, GeoMath.arcDistanceViaChord(from, to), TOLERANCE_METERS),
                    () -> assertEquals(expectedMeters, GeoMath.haversine(from, to), TOLERANCE_METERS)
            );
        }

        @Test
        @DisplayName("交换起点和终点不应改变弦长和弧长")
        void shouldBeSymmetric() {
            GeoPoint from = new GeoPoint(23.1, 113.3);
            GeoPoint to = new GeoPoint(-33.8, 151.2);

            assertAll(
                    () -> assertEquals(GeoMath.chordDistance(from, to),
                            GeoMath.chordDistance(to, from), TOLERANCE_METERS),
                    () -> assertEquals(GeoMath.arcDistanceViaChord(from, to),
                            GeoMath.arcDistanceViaChord(to, from), TOLERANCE_METERS),
                    () -> assertEquals(GeoMath.haversine(from, to),
                            GeoMath.haversine(to, from), TOLERANCE_METERS)
            );
        }

        @ParameterizedTest
        @DisplayName("对跖点及其附近的两种弧长结果均应接近半周长")
        @CsvSource(textBlock = """
                # lat1, lon1, lat2,       lon2,    degrees
                     0,    0,    0, 179.999999, 179.999999
                    30,   60,  -30,       -120,        180
                """)
        void shouldHandleAntipodalAndNearlyAntipodalPoints(
                double lat1, double lon1, double lat2, double lon2, double degrees) {
            GeoPoint from = new GeoPoint(lat1, lon1);
            GeoPoint to = new GeoPoint(lat2, lon2);

            // 接近 180° 时半角正弦接近 1，反求球心角会放大舍入误差
            double toleranceMeters = 0.3;
            double expected = EARTH_RADIUS_METERS * Math.toRadians(degrees);
            assertAll(
                    () -> assertEquals(expected, GeoMath.arcDistanceViaChord(from, to), toleranceMeters),
                    () -> assertEquals(expected, GeoMath.haversine(from, to), toleranceMeters)
            );
        }
    }

    @Nested
    @DisplayName("初始方位角")
    class Bearing {

        @ParameterizedTest
        @DisplayName("以正北为 0° 顺时针计算四个基本方向和四个斜向")
        @CsvSource(textBlock = """
                # lat, lon, degrees
                   10,   0,       0
                   45,  90,      45
                    0,  90,      90
                  -45,  90,     135
                  -10,   0,     180
                  -45, -90,     225
                    0, -90,     270
                   45, -90,     315
                """)
        void shouldMeasureClockwiseFromNorth(double lat, double lon, double degrees) {
            GeoPoint from = new GeoPoint(0, 0);
            GeoPoint to = new GeoPoint(lat, lon);

            assertEquals(degrees, GeoMath.bearing(from, to), TOLERANCE_DEGREES);
        }

        @ParameterizedTest
        @DisplayName("跨越 180° 经线时应沿短弧确定东西方向")
        @CsvSource(textBlock = """
                #   lon1,   lon2, degrees
                   179.9, -179.9,      90
                  -179.9,  179.9,     270
                """)
        void shouldCrossAntimeridianAlongShortArc(double lon1, double lon2, double degrees) {
            GeoPoint from = new GeoPoint(0, lon1);
            GeoPoint to = new GeoPoint(0, lon2);

            assertEquals(degrees, GeoMath.bearing(from, to), TOLERANCE_DEGREES);
        }

        @ParameterizedTest
        @DisplayName("保持纬度和经度差不变时，整体平移经度不应改变初始方位角")
        @CsvSource(textBlock = """
                # lon1, lon2
                     0,   90
                    15,  105
                   150, -120
                """)
        void shouldBeIndependentOfReferenceMeridian(double lon1, double lon2) {
            GeoPoint from = new GeoPoint(30, lon1);
            GeoPoint to = new GeoPoint(30, lon2);

            // 北纬 30° 向东跨越 90° 时，初始东向分量是北向分量的两倍
            assertEquals(63.434948823, GeoMath.bearing(from, to), TOLERANCE_DEGREES);
        }

        @ParameterizedTest
        @DisplayName("重合点和对跖点无法确定唯一的初始方位角")
        @CsvSource(textBlock = """
                # lat1,   lon1, lat2,   lon2
                  23.1,  113.3, 23.1,  113.3
                    45,   -180,   45,    180
                    90,     40,   90,    -10
                     0,      0,    0,    180
                    30,     60,  -30,   -120
                """)
        void shouldRejectUndefinedBearing(double lat1, double lon1, double lat2, double lon2) {
            GeoPoint from = new GeoPoint(lat1, lon1);
            GeoPoint to = new GeoPoint(lat2, lon2);

            assertThrows(IllegalArgumentException.class, () -> GeoMath.bearing(from, to));
        }
    }

    @Nested
    @DisplayName("最终方位角")
    class FinalBearing {

        @ParameterizedTest
        @DisplayName("沿经线或赤道到达终点时应保持行驶方向")
        @CsvSource(textBlock = """
                # lat1,   lon1, lat2,   lon2, degrees
                   -20,     30,   10,     30,       0
                    10,     30,  -20,     30,     180
                     0,  179.9,    0, -179.9,      90
                     0, -179.9,    0,  179.9,     270
                """)
        void shouldPreserveDirectionAlongMeridianOrEquator(
                double lat1, double lon1, double lat2, double lon2, double degrees) {
            GeoPoint from = new GeoPoint(lat1, lon1);
            GeoPoint to = new GeoPoint(lat2, lon2);

            assertEquals(degrees, GeoMath.finalBearing(from, to), TOLERANCE_DEGREES);
        }

        @ParameterizedTest
        @DisplayName("沿同纬度两点间的大圆短弧行驶时应分别计算出发和到达方向")
        @CsvSource(textBlock = """
                # lat, lon2,       initial,         arrival
                   30,   90,  63.434948823,   116.565051177
                   30,  -90, 296.565051177,   243.434948823
                  -30,   90, 116.565051177,    63.434948823
                  -30,  -90, 243.434948823,   296.565051177
                """)
        void shouldFollowTangentAtDestination(
                double lat, double lon2, double initial, double arrival) {
            GeoPoint from = new GeoPoint(lat, 0);
            GeoPoint to = new GeoPoint(lat, lon2);

            assertAll(
                    () -> assertEquals(initial, GeoMath.bearing(from, to), TOLERANCE_DEGREES),
                    () -> assertEquals(arrival, GeoMath.finalBearing(from, to), TOLERANCE_DEGREES)
            );
        }

        @ParameterizedTest
        @DisplayName("重合点和对跖点无法确定唯一的最终方位角")
        @CsvSource(textBlock = """
                # lat1, lon1, lat2, lon2
                    30,   60,   30,   60
                    30,  180,   30, -180
                    30,   60,  -30, -120
                """)
        void shouldRejectUndefinedFinalBearing(double lat1, double lon1, double lat2, double lon2) {
            GeoPoint from = new GeoPoint(lat1, lon1);
            GeoPoint to = new GeoPoint(lat2, lon2);

            assertThrows(IllegalArgumentException.class, () -> GeoMath.finalBearing(from, to));
        }
    }

    @Nested
    @DisplayName("转向角")
    class TurnAngle {

        @ParameterizedTest
        @DisplayName("向北到达路口后，直行为零、右转为正、左转为负、掉头为 -180°")
        @CsvSource(textBlock = """
                # lat, lon, degrees
                    1,   0,       0
                    0,   1,      90
                    0,  -1,     -90
                   -1,   0,    -180
                """)
        void shouldReturnSignedTurnAngle(double lat, double lon, double degrees) {
            GeoPoint from = new GeoPoint(-1, 0);
            GeoPoint via = new GeoPoint(0, 0);
            GeoPoint to = new GeoPoint(lat, lon);

            assertEquals(degrees, GeoMath.turnAngle(from, via, to), TOLERANCE_DEGREES);
        }

        @ParameterizedTest
        @DisplayName("从西北转向东北或反向转弯时应跨过正北取较小的转角")
        @CsvSource(textBlock = """
                # lon, degrees
                   90,      90
                  -90,     -90
                """)
        void shouldWrapAcrossNorth(double lon, double degrees) {
            GeoPoint from = new GeoPoint(-45, lon);
            GeoPoint via = new GeoPoint(0, 0);
            GeoPoint to = new GeoPoint(45, lon);

            assertEquals(degrees, GeoMath.turnAngle(from, via, to), TOLERANCE_DEGREES);
        }

        @Test
        @DisplayName("沿大圆到达转向点时应使用到达方向计算转角")
        void shouldUseArrivalBearingAtViaPoint() {
            GeoPoint from = new GeoPoint(30, 0);
            GeoPoint via = new GeoPoint(30, 90);
            GeoPoint to = new GeoPoint(0, 90);

            // 出发时朝向 63.435°，到达时朝向 116.565°，随后转向正南
            assertEquals(63.434948823, GeoMath.turnAngle(from, via, to), TOLERANCE_DEGREES);
        }

        @Test
        @DisplayName("经过北极后沿同一条大圆继续向南应判为直行")
        void shouldContinueStraightAfterCrossingNorthPole() {
            GeoPoint from = new GeoPoint(80, 0);
            GeoPoint via = new GeoPoint(80, 180);
            GeoPoint to = new GeoPoint(70, 180);

            assertAll(
                    () -> assertEquals(0, GeoMath.bearing(from, via), TOLERANCE_DEGREES),
                    () -> assertEquals(180, GeoMath.finalBearing(from, via), TOLERANCE_DEGREES),
                    () -> assertEquals(0, GeoMath.turnAngle(from, via, to), TOLERANCE_DEGREES)
            );
        }

        @ParameterizedTest
        @DisplayName("任一路段方向不唯一时应拒绝计算转角")
        @CsvSource(textBlock = """
                # lat1, lon1, lat2, lon2
                     0,    0,    1,    0
                    -1,    0,    0,    0
                     0,  180,    1,    0
                    -1,    0,    0, -180
                """)
        void shouldRejectUndefinedSegment(double lat1, double lon1, double lat2, double lon2) {
            GeoPoint from = new GeoPoint(lat1, lon1);
            GeoPoint via = new GeoPoint(0, 0);
            GeoPoint to = new GeoPoint(lat2, lon2);

            assertThrows(IllegalArgumentException.class, () -> GeoMath.turnAngle(from, via, to));
        }
    }
}
