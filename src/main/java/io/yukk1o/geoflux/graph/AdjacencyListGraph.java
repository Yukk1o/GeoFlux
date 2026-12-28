package io.yukk1o.geoflux.graph;

import java.util.*;

/**
 * 使用邻接表存储的有向带权图
 * <p>
 * 允许平行边，双向道路需要分别添加两个方向的边
 *
 * @author Yukk1o
 * @since 2026-12-28
 */
public final class AdjacencyListGraph {

    private final Map<Long, Vertex> vertices = new HashMap<>();
    private final Map<Long, List<Edge>> adjacencyList = new HashMap<>();
    private int edgeCount;

    /**
     * 添加顶点
     *
     * @param vertex 待添加的顶点
     * @throws IllegalArgumentException 顶点 ID 已存在时抛出
     */
    public void addVertex(Vertex vertex) {
        if (vertices.containsKey(vertex.id())) {
            throw new IllegalArgumentException("Vertex with ID " + vertex.id() + " already exists");
        }
        vertices.put(vertex.id(), vertex);
    }

    /**
     * 添加一条有向边，保留起点和终点相同的其他边
     *
     * @param edge 待添加的有向边
     * @throws IllegalArgumentException 任一端点不存在、权重为负数或非有限值时抛出
     */
    public void addEdge(Edge edge) {
        if (!vertices.containsKey(edge.from())) {
            throw new IllegalArgumentException("Vertex with ID " + edge.from() + " not found");
        }
        if (!vertices.containsKey(edge.to())) {
            throw new IllegalArgumentException("Vertex with ID " + edge.to() + " not found");
        }
        if (edge.weight() < 0 || !Double.isFinite(edge.weight())) {
            throw new IllegalArgumentException("Invalid edge weight: " + edge.weight());
        }
        adjacencyList.computeIfAbsent(edge.from(), _ -> new ArrayList<>()).add(edge);
        edgeCount++;
    }

    /**
     * 根据 ID 查询顶点
     *
     * @param id 顶点 ID
     * @return 对应的顶点
     * @throws NoSuchElementException 顶点不存在时抛出
     */
    public Vertex getVertex(long id) {
        if (!vertices.containsKey(id)) {
            throw new NoSuchElementException("Vertex with ID " + id + " not found");
        }
        return vertices.get(id);
    }

    /**
     * 判断顶点是否存在
     *
     * @param id 顶点 ID
     * @return 顶点存在时返回 {@code true}
     */
    public boolean containsVertex(long id) {
        return vertices.containsKey(id);
    }

    /**
     * 查询从指定顶点出发的所有有向边
     *
     * @param id 起点 ID
     * @return 只读的出边列表，顶点没有出边时返回空列表
     * @throws NoSuchElementException 顶点不存在时抛出
     */
    public List<Edge> outgoingEdges(long id) {
        if (!vertices.containsKey(id)) {
            throw new NoSuchElementException("Vertex with ID " + id + " not found");
        }
        return Collections.unmodifiableList(adjacencyList.getOrDefault(id, List.of()));
    }

    /**
     * 获取顶点数量
     *
     * @return 图中的顶点总数
     */
    public int vertexCount() {
        return vertices.size();
    }

    /**
     * 获取有向边数量
     *
     * @return 图中的有向边总数，每条平行边独立计数
     */
    public int edgeCount() {
        return edgeCount;
    }
}
