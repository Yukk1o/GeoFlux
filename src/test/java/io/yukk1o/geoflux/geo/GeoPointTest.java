package io.yukk1o.geoflux.geo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 地理坐标点测试
 *
 * @author Yukk1o
 * @since 2026-12-28
 */
class GeoPointTest {

    @ParameterizedTest
    @CsvSource({
            "23.1291, 113.2644",
            "0, 0",
            "-33.8688, 151.2093",
            "40.7128, -74.0060"
    })
    @DisplayName("合法坐标保留原始经纬度")
    void shouldAcceptValidCoordinates(double lat, double lon) {
        GeoPoint point = new GeoPoint(lat, lon);
        assertEquals(lat, point.lat());
        assertEquals(lon, point.lon());
    }

    @ParameterizedTest
    @CsvSource({
            "90, 180",
            "90, -180",
            "-90, 180",
            "-90, -180"
    })
    @DisplayName("允许经纬度恰好等于上下界")
    void shouldAcceptBoundaryCoordinates(double lat, double lon) {
        assertDoesNotThrow(() -> new GeoPoint(lat, lon));
    }

    @ParameterizedTest
    @ValueSource(doubles = {90.000001, -90.000001, 91, -91})
    @DisplayName("拒绝超出范围的纬度")
    void shouldRejectInvalidLatitude(double lat) {
        assertThrows(IllegalArgumentException.class, () -> new GeoPoint(lat, 0));
    }

    @ParameterizedTest
    @ValueSource(doubles = {180.000001, -180.000001, 181, -181})
    @DisplayName("拒绝超出范围的经度")
    void shouldRejectInvalidLongitude(double lon) {
        assertThrows(IllegalArgumentException.class, () -> new GeoPoint(0, lon));
    }

    @Test
    @DisplayName("拒绝纬度或经度为 NaN 的坐标")
    void shouldRejectNaN() {
        assertThrows(IllegalArgumentException.class, () -> new GeoPoint(Double.NaN, 0));
        assertThrows(IllegalArgumentException.class, () -> new GeoPoint(0, Double.NaN));
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    @DisplayName("拒绝纬度或经度为正负无穷的坐标")
    void shouldRejectInfinity(double infinity) {
        assertThrows(IllegalArgumentException.class, () -> new GeoPoint(infinity, 0));
        assertThrows(IllegalArgumentException.class, () -> new GeoPoint(0, infinity));
    }
}
