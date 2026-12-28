package io.yukk1o.geoflux.osm;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * OSM XML 流式解析器，基于 StAX 逐个解析地图元素
 *
 * @author Yukk1o
 * @see <a href="https://wiki.openstreetmap.org/wiki/OSM_XML">OpenStreetMap Wiki - OSM XML</a>
 * @since 2026-12-28
 */
public class OsmXmlReader {

    /**
     * 读取 OSM XML 文件，并将解析结果交给对应的消费者
     *
     * @param path             OSM 文件路径
     * @param nodeConsumer     节点消费者
     * @param wayConsumer      路径消费者
     * @param relationConsumer 关系消费者
     * @throws IOException        文件读取异常
     * @throws XMLStreamException XML 解析异常
     */
    public void read(Path path,
                     Consumer<OsmNode> nodeConsumer,
                     Consumer<OsmWay> wayConsumer,
                     Consumer<OsmRelation> relationConsumer)
            throws IOException, XMLStreamException {
        // 创建 XML 解析器
        XMLInputFactory factory = XMLInputFactory.newFactory();
        XMLStreamReader reader = null;
        try (InputStream inputStream = Files.newInputStream(path)) {
            // 创建 XML 流式解析器
            reader = factory.createXMLStreamReader(inputStream);

            // 逐个解析地图元素
            while (reader.hasNext()) {
                int event = reader.next();

                // 仅处理开始元素
                if (event != XMLStreamConstants.START_ELEMENT) {
                    continue;
                }

                // 根据元素类型分发解析任务
                switch (reader.getLocalName()) {
                    case "node" -> nodeConsumer.accept(readNode(reader));
                    case "way" -> wayConsumer.accept(readWay(reader));
                    case "relation" -> relationConsumer.accept(readRelation(reader));
                    default -> {}
                }
            }
        } finally {
            if (reader != null) {
                reader.close();
            }
        }
    }

    /**
     * 解析当前节点及其坐标和标签
     *
     * @param reader XML 流式解析器
     * @return 解析结果
     */
    private OsmNode readNode(XMLStreamReader reader)
            throws XMLStreamException {
        long id = Long.parseLong(reader.getAttributeValue(null, "id"));
        double lat = Double.parseDouble(reader.getAttributeValue(null, "lat"));
        double lon = Double.parseDouble(reader.getAttributeValue(null, "lon"));
        Map<String, String> tags = new HashMap<>(16);

        while (reader.hasNext()) {
            int event = reader.next();

            // 当前节点解析结束
            if (event == XMLStreamConstants.END_ELEMENT
                    && "node".equals(reader.getLocalName())) {
                break;
            }

            // 读取节点标签
            if (event == XMLStreamConstants.START_ELEMENT
                    && "tag".equals(reader.getLocalName())) {
                readTag(reader, tags);
            }
        }

        return new OsmNode(id, lat, lon, tags);
    }

    /**
     * 解析当前路径及其节点引用和标签
     *
     * @param reader XML 流式解析器
     * @return 解析结果
     */
    private OsmWay readWay(XMLStreamReader reader)
            throws XMLStreamException {
        long id = Long.parseLong(reader.getAttributeValue(null, "id"));
        List<Long> nodeIds = new ArrayList<>();
        Map<String, String> tags = new HashMap<>(16);

        while (reader.hasNext()) {
            int event = reader.next();

            // 当前节点解析结束
            if (event == XMLStreamConstants.END_ELEMENT
                    && "way".equals(reader.getLocalName())) {
                break;
            }

            if (event != XMLStreamConstants.START_ELEMENT) {
                continue;
            }

            switch (reader.getLocalName()) {
                case "tag" -> readTag(reader, tags);
                case "nd" -> {
                    long ref = Long.parseLong(reader.getAttributeValue(null, "ref"));
                    nodeIds.add(ref);
                }
                default -> throw new IllegalStateException("Unexpected element: " + reader.getLocalName());
            }
        }

        return new OsmWay(id, nodeIds, tags);
    }

    /**
     * 解析当前关系及其成员和标签
     *
     * @param reader XML 流式解析器
     * @return 解析结果
     */
    private OsmRelation readRelation(XMLStreamReader reader)
            throws XMLStreamException {
        long id = Long.parseLong(reader.getAttributeValue(null, "id"));
        List<OsmRelation.Member> members = new ArrayList<>();
        Map<String, String> tags = new HashMap<>(16);

        while (reader.hasNext()) {
            int event = reader.next();

            // 当前节点解析结束
            if (event == XMLStreamConstants.END_ELEMENT
                    && "relation".equals(reader.getLocalName())) {
                break;
            }

            if (event != XMLStreamConstants.START_ELEMENT) {
                continue;
            }

            switch (reader.getLocalName()) {
                case "tag" -> readTag(reader, tags);
                case "member" -> members.add(readMember(reader));
                default -> throw new IllegalStateException("Unexpected element: " + reader.getLocalName());
            }
        }

        return new OsmRelation(id, members, tags);
    }

    /**
     * 读取当前标签的键值对
     *
     * @param reader XML 流式解析器
     * @param tags 标签键值对
     */
    private void readTag(XMLStreamReader reader,
                         Map<String, String> tags) {
        String key = reader.getAttributeValue(null, "k");
        String value = reader.getAttributeValue(null, "v");

        tags.put(key, value);
    }

    /**
     * 读取当前关系成员
     *
     * @param reader XML 流式解析器
     * @return 解析结果
     */
    private OsmRelation.Member readMember(XMLStreamReader reader) {
        String type = reader.getAttributeValue(null, "type");
        long ref = Long.parseLong(reader.getAttributeValue(null, "ref"));
        String role = reader.getAttributeValue(null, "role");

        return new OsmRelation.Member(type, ref, role);
    }
}