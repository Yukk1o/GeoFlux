package io.yukk1o.geoflux.osm;

import java.util.Map;

/**
 * OSM 节点，用于承载从地图文件中解析的原始节点数据。
 * <p>
 * 保留原始经纬度数值，不对坐标范围进行校验。
 *
 * @param id   OSM 节点唯一标识
 * @param lat  原始纬度，单位为度
 * @param lon  原始经度，单位为度
 * @param tags 节点的标签键值对
 * @author Yukk1o
 * @see <a href="https://wiki.openstreetmap.org/wiki/Node">OpenStreetMap Wiki - Node</a>
 * @since 2026-12-28
 */
public record OsmNode(
        long id,
        double lat,
        double lon,
        Map<String, String> tags
) {
}
