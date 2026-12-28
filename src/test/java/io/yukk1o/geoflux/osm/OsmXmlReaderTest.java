package io.yukk1o.geoflux.osm;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import javax.xml.stream.XMLStreamException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * OSM XML 流式解析器测试
 *
 * @author Yukk1o
 * @since 2026-12-28
 */
class OsmXmlReaderTest {

    private static final Path SAMPLE_PATH =
            Path.of("src/test/resources/osm/sample.osm");

    private final OsmXmlReader reader = new OsmXmlReader();

    @TempDir
    Path tempDir;

    @Nested
    @DisplayName("解析示例路网")
    class Sample {

        private final Map<Long, OsmNode> nodes = new HashMap<>();
        private final Map<Long, OsmWay> ways = new HashMap<>();
        private final List<OsmRelation> relations = new ArrayList<>();

        @BeforeEach
        void readSample() throws Exception {
            reader.read(
                    SAMPLE_PATH,
                    node -> nodes.put(node.id(), node),
                    way -> ways.put(way.id(), way),
                    relations::add
            );
        }

        @Test
        @DisplayName("正确解析不包含标签的节点")
        void shouldReadNodeWithoutTags() {
            OsmNode expected = new OsmNode(101L, 23.1000, 113.3000, Map.of());

            assertEquals(expected, nodes.get(101L));
        }

        @Test
        @DisplayName("正确解析包含标签的节点")
        void shouldReadNodeWithTags() {
            OsmNode expected = new OsmNode(102L, 23.1000, 113.3020,
                    Map.of("highway", "traffic_signals"));

            assertEquals(expected, nodes.get(102L));
        }

        @Test
        @DisplayName("保持路径中节点引用的原始顺序")
        void shouldPreserveWayNodeOrder() {
            assertEquals(List.of(101L, 105L, 102L), ways.get(201L).nodeIds());
        }

        @Test
        @DisplayName("完整保留路径的道路类型、中文名称和单行标记")
        void shouldReadWayTags() {
            Map<String, String> expected = Map.of(
                    "highway", "residential",
                    "name", "青禾路",
                    "oneway", "yes"
            );

            assertEquals(expected, ways.get(201L).tags());
        }

        @Test
        @DisplayName("按文件顺序返回连续出现的关系")
        void shouldReadMultipleRelations() {
            List<Long> ids = relations.stream().map(OsmRelation::id).toList();

            assertEquals(List.of(301L, 302L), ids);
        }

        @Test
        @DisplayName("分别保留每个关系的成员顺序和角色")
        void shouldReadRelationMembers() {
            List<OsmRelation.Member> first = List.of(
                    new OsmRelation.Member("way", 201L, "from"),
                    new OsmRelation.Member("node", 102L, "via"),
                    new OsmRelation.Member("way", 202L, "to")
            );
            List<OsmRelation.Member> second = List.of(
                    new OsmRelation.Member("way", 203L, "from"),
                    new OsmRelation.Member("node", 102L, "via"),
                    new OsmRelation.Member("way", 202L, "to")
            );

            assertEquals(List.of(first, second), relations.stream().map(OsmRelation::members).toList());
        }

        @Test
        @DisplayName("连续关系的转向限制标签互不覆盖")
        void shouldKeepRelationTagsSeparate() {
            List<Map<String, String>> expected = List.of(
                    Map.of("type", "restriction", "restriction", "no_left_turn"),
                    Map.of("type", "restriction", "restriction", "no_right_turn")
            );

            assertEquals(expected, relations.stream().map(OsmRelation::tags).toList());
        }
    }

    private Path writeOsm(String xml) throws IOException {
        return Files.writeString(tempDir.resolve("test.osm"), xml);
    }

    @Nested
    @DisplayName("边界情况")
    class BoundaryCases {

        @Test
        @DisplayName("忽略元数据并继续解析后面的节点")
        void shouldIgnoreMetadata() throws Exception {
            Path path = writeOsm("""
                    <osm version="0.6">
                        <note>测试数据</note>
                        <meta osm_base="2026-01-01T00:00:00Z"/>
                        <bounds minlat="23" minlon="113" maxlat="24" maxlon="114"/>
                        <node id="101" lat="23.1" lon="113.3"/>
                    </osm>
                    """);

            List<OsmNode> parsed = new ArrayList<>();
            reader.read(path, parsed::add,
                    _ -> fail("不应产生路径"),
                    _ -> fail("不应产生关系"));

            assertEquals(List.of(new OsmNode(101L, 23.1, 113.3, Map.of())), parsed);
        }

        @Test
        @DisplayName("空地图不触发任何地图元素回调")
        void shouldReadEmptyOsm() throws Exception {
            Path path = writeOsm("""
                    <osm version="0.6">
                    </osm>
                    """);

            reader.read(path,
                    _ -> fail("不应产生节点"),
                    _ -> fail("不应产生路径"),
                    _ -> fail("不应产生关系"));
        }

        @Test
        @DisplayName("闭合路径保留重复的节点引用和原始顺序")
        void shouldPreserveRepeatedNodeReferences() throws Exception {
            Path path = writeOsm("""
                    <osm version="0.6">
                        <way id="201">
                            <nd ref="101"/>
                            <nd ref="102"/>
                            <nd ref="103"/>
                            <nd ref="101"/>
                        </way>
                    </osm>
                    """);

            List<OsmWay> parsed = new ArrayList<>();
            reader.read(path,
                    _ -> fail("不应产生节点"),
                    parsed::add,
                    _ -> fail("不应产生关系")
            );

            assertEquals(List.of(new OsmWay(201L, List.of(101L, 102L, 103L, 101L), Map.of())), parsed);
        }

        @ParameterizedTest
        @DisplayName("正确解析超过 int 范围的节点 ID")
        @ValueSource(longs = {
                2147483648L,
                4294967296L,
                Long.MAX_VALUE
        })
        void shouldReadLargeNodeId(long id) throws Exception {
            Path path = writeOsm("""
                    <osm version="0.6">
                        <node id="%d" lat="23.1" lon="113.3"/>
                    </osm>
                    """.formatted(id));

            List<Long> ids = new ArrayList<>();

            reader.read(
                    path,
                    node -> ids.add(node.id()),
                    _ -> fail("不应产生路径"),
                    _ -> fail("不应产生关系")
            );

            assertEquals(List.of(id), ids);
        }

        @Test
        @DisplayName("关系成员的空角色保留为空字符串")
        void shouldReadEmptyMemberRole() throws Exception {
            Path path = writeOsm("""
                    <osm version="0.6">
                        <relation id="301">
                            <member type="way" ref="201" role=""/>
                        </relation>
                    </osm>
                    """);

            List<String> roles = new ArrayList<>();

            reader.read(path,
                    _ -> fail("不应产生节点"),
                    _ -> fail("不应产生路径"),
                    relation -> relation.members()
                            .forEach(member -> roles.add(member.role()))
            );

            assertEquals(List.of(""), roles);
        }

        @Test
        @DisplayName("保留超出地理范围的原始坐标")
        void shouldPreserveOutOfRangeCoordinates() throws Exception {
            Path path = writeOsm("""
                    <osm version="0.6">
                        <node id="101" lat="91" lon="181"/>
                    </osm>
                    """);

            List<OsmNode> parsed = new ArrayList<>();
            reader.read(path, parsed::add,
                    _ -> fail("不应产生路径"),
                    _ -> fail("不应产生关系"));

            assertEquals(List.of(new OsmNode(101L, 91, 181, Map.of())), parsed);
        }
    }

    @Nested
    @DisplayName("异常情况")
    class ExceptionalCases {

        @Test
        @DisplayName("读取不存在的文件时抛出异常")
        void shouldThrowWhenFileNotFound() {
            Path path = tempDir.resolve("missing.osm");

            assertThrows(NoSuchFileException.class, () ->
                    reader.read(path, _ -> {}, _ -> {}, _ -> {})
            );
        }

        @ParameterizedTest
        @DisplayName("XML 格式错误时抛出异常")
        @ValueSource(strings = {
                "<osm>",
                "<osm></node>",
                "<osm><node id=\"1\" lat=\"0\" lon=\"0\"></osm>",
                "<osm></osm><osm></osm>"
        })
        void shouldThrowWhenXmlMalformed(String xml) throws IOException {
            Path path = writeOsm(xml);

            assertThrows(XMLStreamException.class, () ->
                    reader.read(path, _ -> {}, _ -> {}, _ -> {})
            );
        }

        @Test
        @DisplayName("读取零字节文件时抛出异常")
        void shouldThrowWhenFileEmpty() throws IOException {
            Path path = writeOsm("");

            assertThrows(XMLStreamException.class, () ->
                    reader.read(path, _ -> {}, _ -> {}, _ -> {})
            );
        }

        @ParameterizedTest
        @ValueSource(strings = {"abc", "", "12.5", "9223372036854775808"})
        @DisplayName("节点 ID 无法解析为 long 时抛出异常")
        void shouldThrowWhenIdInvalid(String id) throws IOException {
            Path path = writeOsm("""
                    <osm version="0.6">
                        <node id="%s" lat="23.1" lon="113.3"/>
                    </osm>
                    """.formatted(id));

            assertThrows(NumberFormatException.class, () ->
                    reader.read(path, _ -> {}, _ -> {}, _ -> {})
            );
        }

        @ParameterizedTest
        @CsvSource({"abc, 113.3", "23.1, 12.3.4"})
        @DisplayName("经纬度格式非法时抛出异常")
        void shouldThrowWhenCoordinateFormatInvalid(String lat, String lon) throws IOException {
            Path path = writeOsm("""
                    <osm version="0.6">
                        <node id="101" lat="%s" lon="%s"/>
                    </osm>
                    """.formatted(lat, lon));

            assertThrows(NumberFormatException.class, () ->
                    reader.read(path, _ -> {}, _ -> {}, _ -> {})
            );
        }
    }
}
