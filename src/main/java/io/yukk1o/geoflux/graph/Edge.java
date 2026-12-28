package io.yukk1o.geoflux.graph;

/**
 * 从起点指向终点的有向边
 * <p>
 * 同一张图中的边应使用相同的权重含义和单位，例如距离（米）或通行时间（秒）
 *
 * @param from   起点 ID
 * @param to     终点 ID
 * @param weight 沿该方向通行的代价，取有限的非负数
 * @author Yukk1o
 * @since 2026-12-28
 */
public record Edge(long from, long to, double weight) {
}
