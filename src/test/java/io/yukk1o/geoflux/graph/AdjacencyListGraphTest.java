package io.yukk1o.geoflux.graph;

import io.yukk1o.geoflux.geo.GeoPoint;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 邻接表有向带权图测试
 *
 * @author Yukk1o
 * @since 2026-12-28
 */
class AdjacencyListGraphTest {

    @Nested
    @DisplayName("初始化")
    class Initialization {

        @Test
        @DisplayName("初始化后图应为空")
        void shouldBeEmptyInitially() {
            AdjacencyListGraph graph = new AdjacencyListGraph();

            assertEquals(0, graph.vertexCount());
            assertEquals(0, graph.edgeCount());
        }
    }

    @Nested
    @DisplayName("顶点操作")
    class VertexOperations {

        @Test
        @DisplayName("正确添加顶点")
        void shouldAddVertex() {
            AdjacencyListGraph graph = new AdjacencyListGraph();
            Vertex vertex = new Vertex(1, new GeoPoint(0, 0));

            graph.addVertex(vertex);

            assertAll(
                    () -> assertTrue(graph.containsVertex(1)),
                    () -> assertEquals(1, graph.vertexCount()),
                    () -> assertEquals(vertex, graph.getVertex(1))
            );
        }

        @Test
        @DisplayName("正确添加多个顶点")
        void shouldAddMultipleVertices() {
            AdjacencyListGraph graph = new AdjacencyListGraph();

            graph.addVertex(new Vertex(1, new GeoPoint(0, 0)));
            graph.addVertex(new Vertex(2, new GeoPoint(0, 0)));

            assertAll(
                    () -> assertTrue(graph.containsVertex(1)),
                    () -> assertTrue(graph.containsVertex(2)),
                    () -> assertEquals(2, graph.vertexCount())
            );
        }

        @Test
        @DisplayName("图不应包含未添加的顶点")
        void shouldNotContainMissingVertex() {
            AdjacencyListGraph graph = createGraph(1);

            assertFalse(graph.containsVertex(2));
        }

        @Test
        @DisplayName("查询不存在的顶点时抛出异常")
        void shouldThrowWhenVertexNotFound() {
            AdjacencyListGraph graph = new AdjacencyListGraph();

            assertThrows(NoSuchElementException.class,
                    () -> graph.getVertex(1));
        }

        @Test
        @DisplayName("添加重复 ID 的顶点时抛出异常")
        void shouldRejectDuplicateVertex() {
            AdjacencyListGraph graph = new AdjacencyListGraph();
            Vertex original = new Vertex(1, new GeoPoint(0, 0));
            Vertex duplicate = new Vertex(1, new GeoPoint(10, 20));

            graph.addVertex(original);

            assertThrows(IllegalArgumentException.class,
                    () -> graph.addVertex(duplicate));

            assertAll(
                    () -> assertEquals(1, graph.vertexCount()),
                    () -> assertEquals(original, graph.getVertex(1))
            );
        }
    }

    @Nested
    @DisplayName("边操作")
    class EdgeOperations {

        @Test
        @DisplayName("添加有向边后仅起点增加一条出边")
        void shouldAddDirectedEdge() {
            AdjacencyListGraph graph = createGraph(1, 2);
            Edge edge = new Edge(1, 2, 100.0);

            graph.addEdge(edge);

            assertAll(
                    () -> assertEquals(1, graph.edgeCount()),
                    () -> assertEquals(List.of(edge), graph.outgoingEdges(1)),
                    () -> assertTrue(graph.outgoingEdges(2).isEmpty())
            );
        }

        @ParameterizedTest
        @DisplayName("起点或终点不存在时拒绝添加边")
        @CsvSource(textBlock = """
                # from, to
                     3,  2
                     1,  3
                     3,  4
                """)
        void shouldRejectMissingEndpoint(long from, long to) {
            AdjacencyListGraph graph = createGraph(1, 2);

            assertThrows(IllegalArgumentException.class,
                    () -> graph.addEdge(new Edge(from, to, 0)));
        }

        @ParameterizedTest
        @DisplayName("拒绝添加权重非法的边")
        @ValueSource(doubles = {
                -1.0,
                -0.001,
                Double.NaN,
                Double.POSITIVE_INFINITY,
                Double.NEGATIVE_INFINITY
        })
        void shouldRejectInvalidWeight(double weight) {
            AdjacencyListGraph graph = createGraph(1, 2);

            assertThrows(IllegalArgumentException.class,
                    () -> graph.addEdge(new Edge(1, 2, weight)));
        }

        @Test
        @DisplayName("允许添加权重为零的边")
        void shouldAllowZeroWeight() {
            AdjacencyListGraph graph = createGraph(1, 2);
            Edge edge = new Edge(1, 2, 0);

            graph.addEdge(edge);

            assertAll(
                    () -> assertEquals(1, graph.edgeCount()),
                    () -> assertEquals(List.of(edge), graph.outgoingEdges(1))
            );
        }

        @Test
        @DisplayName("允许两个顶点之间存在平行边")
        void shouldAllowParallelEdges() {
            AdjacencyListGraph graph = createGraph(1, 2);
            Edge first = new Edge(1, 2, 100.0);
            Edge second = new Edge(1, 2, 200.0);

            graph.addEdge(first);
            graph.addEdge(second);

            assertAll(
                    () -> assertEquals(2, graph.edgeCount()),
                    () -> assertEquals(List.of(first, second), graph.outgoingEdges(1))
            );
        }

        @Test
        @DisplayName("添加边失败后图的状态应该保持不变")
        void shouldPreserveGraphWhenAddingEdgeFails() {
            AdjacencyListGraph graph = createGraph(1, 2);
            Edge original = new Edge(1, 2, 100.0);
            graph.addEdge(original);

            assertThrows(IllegalArgumentException.class,
                    () -> graph.addEdge(new Edge(1, 2, -100.0)));

            assertAll(
                    () -> assertEquals(1, graph.edgeCount()),
                    () -> assertEquals(List.of(original), graph.outgoingEdges(1))
            );
        }

        @Test
        @DisplayName("允许添加起点和终点相同的自环边")
        void shouldAllowSelfLoop() {
            AdjacencyListGraph graph = createGraph(1);
            Edge loop = new Edge(1, 1, 100.0);

            graph.addEdge(loop);

            assertAll(
                    () -> assertEquals(1, graph.edgeCount()),
                    () -> assertEquals(List.of(loop), graph.outgoingEdges(1))
            );
        }
    }

    @Nested
    @DisplayName("邻接查询")
    class AdjacencyQuery {

        @Test
        @DisplayName("正确返回指定顶点的所有出边")
        void shouldReturnOutgoingEdges() {
            AdjacencyListGraph graph = createGraph(1, 2, 3);
            Edge first = new Edge(1, 2, 100.0);
            Edge second = new Edge(1, 3, 200.0);

            graph.addEdge(first);
            graph.addEdge(second);

            assertEquals(List.of(first, second), graph.outgoingEdges(1));
        }

        @Test
        @DisplayName("出边列表不应包含入边")
        void shouldExcludeIncomingEdges() {
            AdjacencyListGraph graph = createGraph(1, 2);
            Edge outgoing = new Edge(1, 2, 100.0);
            Edge incoming = new Edge(2, 1, 200.0);

            graph.addEdge(outgoing);
            graph.addEdge(incoming);

            assertEquals(List.of(outgoing), graph.outgoingEdges(1));
        }

        @Test
        @DisplayName("出边列表不应包含与该顶点无关的边")
        void shouldExcludeUnrelatedEdges() {
            AdjacencyListGraph graph = createGraph(1, 2, 3);
            Edge outgoing = new Edge(1, 2, 100.0);
            Edge unrelated = new Edge(2, 3, 200.0);

            graph.addEdge(outgoing);
            graph.addEdge(unrelated);

            assertEquals(List.of(outgoing), graph.outgoingEdges(1));
        }

        @Test
        @DisplayName("孤立顶点的出边列表应为空")
        void shouldReturnEmptyListForIsolatedVertex() {
            AdjacencyListGraph graph = createGraph(1);

            assertEquals(List.of(), graph.outgoingEdges(1));
        }

        @Test
        @DisplayName("查询不存在的顶点的出边时抛出异常")
        void shouldThrowWhenVertexNotFound() {
            AdjacencyListGraph graph = new AdjacencyListGraph();

            assertThrows(NoSuchElementException.class,
                    () -> graph.outgoingEdges(1));
        }

        @Test
        @DisplayName("不允许外部修改出边列表")
        void shouldPreventExternalModification() {
            AdjacencyListGraph graph = createGraph(1, 2);
            Edge edge = new Edge(1, 2, 100.0);
            graph.addEdge(edge);

            assertThrows(UnsupportedOperationException.class,
                    () -> graph.outgoingEdges(1).add(new Edge(2, 1, 200.0)));
        }
    }

    private static AdjacencyListGraph createGraph(long... vertexIds) {
        AdjacencyListGraph graph = new AdjacencyListGraph();
        for (long id : vertexIds) {
            graph.addVertex(new Vertex(id, new GeoPoint(0, 0)));
        }
        return graph;
    }
}
