package io.yukk1o.geoflux.osm;

import java.util.List;
import java.util.Map;

/**
 * OSM 关系，用于描述多个地图元素之间的逻辑关系
 *
 * @param id      OSM 关系唯一标识
 * @param members 有序的关系成员列表
 * @param tags    关系的标签键值对
 * @author Yukk1o
 * @see <a href="https://wiki.openstreetmap.org/wiki/Relation">OpenStreetMap Wiki - Relation</a>
 * @since 2026-12-28
 */
public record OsmRelation(
        long id,
        List<Member> members,
        Map<String, String> tags
) {

    /**
     * OSM 关系成员，用于引用地图元素并描述其在关系中的角色
     *
     * @param type 元素类型，可取 {@code node}、{@code way} 或 {@code relation}
     * @param ref  被引用元素的 ID
     * @param role 成员在关系中的角色，如 {@code from}、{@code via}、{@code to}，可为空字符串
     */
    public record Member(
            String type,
            long ref,
            String role
    ) {
    }
}