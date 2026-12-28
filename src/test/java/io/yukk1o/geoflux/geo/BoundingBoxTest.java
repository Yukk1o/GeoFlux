package io.yukk1o.geoflux.geo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 地理包围盒测试
 *
 * @author Yukk1o
 * @since 2026-12-28
 */
class BoundingBoxTest {

    @Nested
    @DisplayName("初始化")
    class Initialization {

        @Test
        @DisplayName("初始化后包围盒应为空")
        void shouldBeEmptyInitially() {
            BoundingBox box = new BoundingBox();

            assertTrue(box.isEmpty());
        }

        @Test
        @DisplayName("添加原点后包围盒应为非空")
        void shouldNotBeEmptyAfterAddingOrigin() {
            BoundingBox box = new BoundingBox();

            box.extend(new GeoPoint(0, 0));

            assertFalse(box.isEmpty());
        }

        @Test
        @DisplayName("初始化时应从第一个点确定包围盒")
        void shouldInitializeBoundsFromFirstPoint() {
            BoundingBox box = new BoundingBox();
            GeoPoint point = new GeoPoint(23.1, 113.3);

            box.extend(point);

            assertBounds(box, 23.1, 23.1, 113.3, 113.3);
        }
    }

    @Nested
    @DisplayName("工厂方法")
    class Factory {

        @Test
        @DisplayName("根据两个坐标点创建包围盒")
        void shouldCreateFromTwoPoints() {
            GeoPoint first = new GeoPoint(23.1, 113.4);
            GeoPoint second = new GeoPoint(23.3, 113.2);

            BoundingBox box = BoundingBox.of(first, second);

            assertBounds(box, 23.1, 23.3, 113.2, 113.4);
        }

        @Test
        @DisplayName("根据两组经纬度创建包围盒")
        void shouldCreateFromCoordinates() {
            BoundingBox box = BoundingBox.of(-12.5, -75.25, 23.1, 45.5);

            assertBounds(box, -12.5, 23.1, -75.25, 45.5);
        }

        @ParameterizedTest
        @DisplayName("两个对角点的输入顺序不应影响包围盒边界")
        @CsvSource(textBlock = """
                # lat1, lon1, lat2, lon2
                    10,   20,   30,   40
                    30,   40,   10,   20
                    10,   40,   30,   20
                    30,   20,   10,   40
                """)
        void shouldCreateRegardlessOfPointOrder(
                double lat1, double lon1,
                double lat2, double lon2) {
            BoundingBox box = BoundingBox.of(lat1, lon1, lat2, lon2);

            assertBounds(box, 10, 30, 20, 40);
        }

        @Test
        @DisplayName("两个相同坐标点应创建非空的单点包围盒")
        void shouldCreateFromIdenticalPoints() {
            GeoPoint point = new GeoPoint(23.1, 113.3);

            BoundingBox box = BoundingBox.of(point, point);

            assertFalse(box.isEmpty());
            assertBounds(box, 23.1, 23.1, 113.3, 113.3);
        }
    }

    @Nested
    @DisplayName("动态扩展")
    class Extension {

        static Stream<List<GeoPoint>> insertionOrders() {
            GeoPoint a = new GeoPoint(10, 20);
            GeoPoint b = new GeoPoint(30, 40);
            GeoPoint c = new GeoPoint(5, 50);

            return Stream.of(
                    List.of(a, b, c),
                    List.of(a, c, b),
                    List.of(b, a, c),
                    List.of(b, c, a),
                    List.of(c, a, b),
                    List.of(c, b, a)
            );
        }

        @ParameterizedTest
        @DisplayName("添加多个坐标时正确扩展包围盒")
        @CsvSource(textBlock = """
                # lat, lon, minLat, maxLat, minLon, maxLon
                    5,  30,      5,     30,     20,     40
                   35,  30,     10,     35,     20,     40
                   20,  15,     10,     30,     15,     40
                   20,  45,     10,     30,     20,     45
                   35,  45,     10,     35,     20,     45
                    5,  15,      5,     30,     15,     40
                """)
        void shouldExpandBoundsWithMultiplePoints(
                double lat, double lon,
                double minLat, double maxLat,
                double minLon, double maxLon) {
            BoundingBox box = createBox();

            box.extend(new GeoPoint(lat, lon));

            assertBounds(box, minLat, maxLat, minLon, maxLon);
        }

        @ParameterizedTest
        @DisplayName("添加内部点不应改变包围盒边界")
        @CsvSource(textBlock = """
                # lat,    lon
                  20.0,   30.0
                  10.001, 30.0
                  29.999, 30.0
                  20.0,   20.001
                  20.0,   39.999
                  10.001, 20.001
                  10.001, 39.999
                  29.999, 20.001
                  29.999, 39.999
                """)
        void shouldNotChangeBoundsForInteriorPoint(double lat, double lon) {
            BoundingBox box = createBox();

            box.extend(new GeoPoint(lat, lon));

            assertBounds(box, 10.0, 30.0, 20.0, 40.0);
        }

        @Test
        @DisplayName("重复添加同一坐标应保持包围盒边界不变")
        void shouldBeIdempotent() {
            BoundingBox box = createBox();
            GeoPoint point = new GeoPoint(40.0, 50.0);

            box.extend(point);
            assertBounds(box, 10.0, 40.0, 20.0, 50.0);

            box.extend(point);
            assertBounds(box, 10.0, 40.0, 20.0, 50.0);
        }

        @ParameterizedTest
        @DisplayName("坐标添加顺序不应影响最终包围盒边界")
        @MethodSource("insertionOrders")
        void shouldBeIndependentOfInsertionOrder(List<GeoPoint> points) {
            BoundingBox box = new BoundingBox();

            points.forEach(box::extend);

            assertBounds(box, 5.0, 30.0, 20.0, 50.0);
        }

        @ParameterizedTest
        @DisplayName("正确处理经纬度均为负数的坐标")
        @CsvSource(textBlock = """
                # lat, lon, minLat, maxLat, minLon, maxLon
                  -10, -20,    -20,    -10,    -30,    -20
                  -30, -40,    -30,    -20,    -40,    -30
                  -10, -40,    -20,    -10,    -40,    -30
                  -30, -20,    -30,    -20,    -30,    -20
                """)
        void shouldHandleNegativeCoordinates(
                double lat, double lon,
                double minLat, double maxLat,
                double minLon, double maxLon) {
            BoundingBox box = new BoundingBox();

            box.extend(new GeoPoint(-20.0, -30.0));
            box.extend(new GeoPoint(lat, lon));

            assertBounds(box, minLat, maxLat, minLon, maxLon);
        }
    }

    @Nested
    @DisplayName("空间包含")
    class Containment {

        private final BoundingBox box = createBox();

        @ParameterizedTest
        @DisplayName("包围盒应包含内部坐标点")
        @CsvSource(textBlock = """
                # lat,    lon
                  20.0,   30.0
                  12.5,   38.25
                  10.001, 30.0
                  29.999, 30.0
                  20.0,   20.001
                  20.0,   39.999
                """)
        void shouldContainInteriorPoint(double lat, double lon) {
            assertTrue(box.contains(new GeoPoint(lat, lon)));
        }

        @ParameterizedTest
        @DisplayName("包围盒应包含边界上的坐标点")
        @CsvSource(textBlock = """
                # lat,  lon
                  10.0, 30.0
                  30.0, 30.0
                  20.0, 20.0
                  20.0, 40.0
                """)
        void shouldContainBoundaryPoint(double lat, double lon) {
            assertTrue(box.contains(new GeoPoint(lat, lon)));
        }

        @ParameterizedTest
        @DisplayName("包围盒应包含四个顶点")
        @CsvSource(textBlock = """
                # lat,  lon
                  10.0, 20.0
                  10.0, 40.0
                  30.0, 20.0
                  30.0, 40.0
                """)
        void shouldContainCornerPoint(double lat, double lon) {
            assertTrue(box.contains(new GeoPoint(lat, lon)));
        }

        @ParameterizedTest
        @DisplayName("包围盒不应包含外部坐标点")
        @CsvSource(textBlock = """
                # lat,    lon
                   9.999, 30.0
                  30.001, 30.0
                  20.0,   19.999
                  20.0,   40.001
                   9.999, 19.999
                   9.999, 40.001
                  30.001, 19.999
                  30.001, 40.001
                """)
        void shouldNotContainExteriorPoint(double lat, double lon) {
            assertFalse(box.contains(new GeoPoint(lat, lon)));
        }

        @Test
        @DisplayName("空包围盒不应包含任何坐标点")
        void shouldNotContainPointWhenEmpty() {
            BoundingBox emptyBox = new BoundingBox();

            assertFalse(emptyBox.contains(new GeoPoint(10.0, 20.0)));
        }

        @Test
        @DisplayName("单点包围盒应包含自身坐标")
        void shouldContainSinglePoint() {
            BoundingBox singlePointBox = new BoundingBox();
            GeoPoint point = new GeoPoint(10.0, 20.0);

            singlePointBox.extend(point);

            assertTrue(singlePointBox.contains(point));
        }
    }

    @Nested
    @DisplayName("空间相交")
    class Intersection {

        private final BoundingBox box = createBox();

        @ParameterizedTest
        @DisplayName("存在重叠区域的包围盒应相交")
        @CsvSource(textBlock = """
                # minLat, minLon, maxLat, maxLon
                       5,     15,     15,     25
                       5,     35,     15,     45
                      25,     15,     35,     25
                      25,     35,     35,     45
                       5,     25,     35,     35
                      15,     15,     25,     45
                """)
        void shouldIntersectOverlappingBoxes(
                double minLat, double minLon,
                double maxLat, double maxLon) {
            BoundingBox other = BoundingBox.of(minLat, minLon, maxLat, maxLon);
            assertTrue(box.intersects(other));
            assertTrue(other.intersects(box));
        }

        @ParameterizedTest
        @DisplayName("完全分离的包围盒不应相交")
        @CsvSource(textBlock = """
                # minLat, minLon, maxLat, maxLon
                       0,     20,      9,     40
                      31,     20,     40,     40
                      10,      0,     30,     19
                      10,     41,     30,     50
                       0,      0,      9,     19
                       0,     41,      9,     50
                      31,      0,     40,     19
                      31,     41,     40,     50
                """)
        void shouldNotIntersectDisjointBoxes(
                double minLat, double minLon,
                double maxLat, double maxLon) {
            BoundingBox other = BoundingBox.of(minLat, minLon, maxLat, maxLon);
            assertFalse(box.intersects(other));
            assertFalse(other.intersects(box));
        }

        @Test
        @DisplayName("完全包含的两个包围盒应相交")
        void shouldIntersectContainedBox() {
            BoundingBox other = BoundingBox.of(15, 25, 25, 35);

            assertTrue(box.intersects(other));
            assertTrue(other.intersects(box));
        }

        @ParameterizedTest
        @DisplayName("仅边界接触的包围盒应相交")
        @CsvSource(textBlock = """
                # minLat, minLon, maxLat, maxLon
                       0,     25,     10,     35
                      30,     25,     40,     35
                      15,     10,     25,     20
                      15,     40,     25,     50
                """)
        void shouldIntersectEdgeTouchingBoxes(
                double minLat, double minLon,
                double maxLat, double maxLon) {
            BoundingBox other = BoundingBox.of(minLat, minLon, maxLat, maxLon);
            assertTrue(box.intersects(other));
            assertTrue(other.intersects(box));
        }

        @ParameterizedTest
        @DisplayName("仅顶点接触的包围盒应相交")
        @CsvSource(textBlock = """
                # minLat, minLon, maxLat, maxLon
                       0,     10,     10,     20
                       0,     40,     10,     50
                      30,     10,     40,     20
                      30,     40,     40,     50
                """)
        void shouldIntersectCornerTouchingBoxes(
                double minLat, double minLon,
                double maxLat, double maxLon) {
            BoundingBox other = BoundingBox.of(minLat, minLon, maxLat, maxLon);
            assertTrue(box.intersects(other));
            assertTrue(other.intersects(box));
        }

        @Test
        @DisplayName("非空包围盒应与自身相交")
        void shouldIntersectItself() {
            assertTrue(box.intersects(box));
        }

        @Test
        @DisplayName("空包围盒不应与任何包围盒相交")
        void shouldNotIntersectWhenEmpty() {
            BoundingBox nonEmptyBox = createBox();
            BoundingBox emptyBox = new BoundingBox();

            assertFalse(emptyBox.intersects(nonEmptyBox));
            assertFalse(nonEmptyBox.intersects(emptyBox));

            BoundingBox otherEmptyBox = new BoundingBox();
            assertFalse(otherEmptyBox.intersects(emptyBox));
            assertFalse(emptyBox.intersects(otherEmptyBox));
        }

        @ParameterizedTest
        @DisplayName("包围盒的相交关系应具有对称性")
        @CsvSource(textBlock = """
                # minLat, minLon, maxLat, maxLon
                       5,     15,     15,     25
                      15,     25,     25,     35
                       0,      0,      5,      5
                      30,     40,     40,     50
                      15,     40,     25,     50
                """)
        void shouldBeSymmetric(
                double minLat, double minLon,
                double maxLat, double maxLon) {
            BoundingBox other = BoundingBox.of(minLat, minLon, maxLat, maxLon);
            assertEquals(box.intersects(other), other.intersects(box));
        }
    }

    @Nested
    @DisplayName("中心点")
    class Center {

        private static final double EPSILON = 1e-9;

        @ParameterizedTest
        @DisplayName("正确计算包围盒的中心点")
        @CsvSource(textBlock = """
                # minLat, minLon, maxLat, maxLon, expectedLat, expectedLon
                      10,     20,     30,     40,          20,          30
                    23.1,  113.2,   23.4,  113.7,       23.25,      113.45
                     -35,    -75,    -10,    -40,       -22.5,       -57.5
                      12,     25,     12,     35,          12,          30
                      10,     42,     30,     42,          20,          42
                """)
        void shouldCalculateCenter(
                double minLat, double minLon,
                double maxLat, double maxLon,
                double expectedLat, double expectedLon) {
            BoundingBox box = BoundingBox.of(minLat, minLon, maxLat, maxLon);
            GeoPoint center = box.center();
            assertEquals(expectedLat, center.lat(), EPSILON);
            assertEquals(expectedLon, center.lon(), EPSILON);
        }

        @Test
        @DisplayName("单点包围盒的中心点应为该点自身")
        void shouldReturnSinglePointAsCenter() {
            BoundingBox box = new BoundingBox();
            box.extend(new GeoPoint(23.1, 113.3));
            GeoPoint center = box.center();
            assertEquals(23.1, center.lat(), EPSILON);
            assertEquals(113.3, center.lon(), EPSILON);
        }

        @ParameterizedTest
        @DisplayName("跨越赤道或本初子午线时应正确计算中心点")
        @CsvSource(textBlock = """
                # minLat, minLon, maxLat, maxLon, expectedLat, expectedLon
                     -10,     20,     30,     40,          10,          30
                      10,    -50,     30,     20,          20,         -15
                     -30,    -60,     10,     20,         -10,         -20
                     -10,    -20,     10,     20,           0,           0
                """)
        void shouldCalculateCenterAcrossZero(
                double minLat, double minLon,
                double maxLat, double maxLon,
                double expectedLat, double expectedLon) {
            BoundingBox box = BoundingBox.of(minLat, minLon, maxLat, maxLon);
            GeoPoint center = box.center();
            assertEquals(expectedLat, center.lat(), EPSILON);
            assertEquals(expectedLon, center.lon(), EPSILON);
        }

        @Test
        @DisplayName("获取空包围盒的中心点时应抛出异常")
        void shouldThrowWhenGettingCenterOfEmptyBox() {
            BoundingBox box = new BoundingBox();
            assertThrows(IllegalStateException.class, box::center);
        }
    }

    private void assertBounds(BoundingBox box,
                              double minLat, double maxLat,
                              double minLon, double maxLon) {
        assertAll(
                () -> assertEquals(minLat, box.minLat()),
                () -> assertEquals(maxLat, box.maxLat()),
                () -> assertEquals(minLon, box.minLon()),
                () -> assertEquals(maxLon, box.maxLon())
        );
    }

    private BoundingBox createBox() {
        BoundingBox box = new BoundingBox();

        box.extend(new GeoPoint(10.0, 20.0));
        box.extend(new GeoPoint(30.0, 40.0));

        return box;
    }
}
