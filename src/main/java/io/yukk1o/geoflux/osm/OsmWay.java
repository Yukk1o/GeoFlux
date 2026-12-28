package io.yukk1o.geoflux.osm;

import java.util.List;
import java.util.Map;

/**
 * OSM 路径，通过有序的节点引用描述线状或面状地理要素。
 *
 * @param id      OSM 路径唯一标识
 * @param nodeIds 按路径顺序排列的节点 ID 列表
 * @param tags    路径的标签键值对
 * @author Yukk1o
 * @see <a href="https://wiki.openstreetmap.org/wiki/Way">OpenStreetMap Wiki - Way</a>
 * @since 2026-12-28
 */
public record OsmWay(
        long id,
        List<Long> nodeIds,
        Map<String, String> tags
) {
}
