package io.yukk1o.geoflux.graph;

import io.yukk1o.geoflux.geo.GeoPoint;

/**
 * 路网中的顶点
 *
 * @param id    图内唯一的顶点 ID
 * @param point 顶点的地理坐标
 * @author Yukk1o
 * @since 2026-12-28
 */
public record Vertex(long id, GeoPoint point) {
}
