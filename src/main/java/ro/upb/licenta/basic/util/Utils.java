package ro.upb.licenta.basic.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.xqhs.flash.core.composite.CompositeAgent;
import net.xqhs.flash.core.node.Node;
import net.xqhs.flash.core.shard.AgentShard;
import net.xqhs.flash.core.util.MultiTreeMap;
import net.xqhs.flash.local.LocalPylon;
import net.xqhs.flash.local.LocalPylon.SimpleLocalMessaging;

import java.io.IOException;

/**
 * Utility methods for assembling and configuring local FLASH-MAS entities
 * ({@link Node}, {@link LocalPylon},
 * {@link CompositeAgent}, and {@link AgentShard} instances) and serializing
 * JSON agent payloads.
 */
public final class Utils {
    /**
     * Shared Jackson mapper used for JSON serialization and deserialization across agents.
     */
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    /**
     * Prevents instantiation of this utility class.
     */
    private Utils() {
    }

    /**
     * Assembles a {@link CompositeAgent}, attaches its direct {@link LocalPylon}
     * parent context via
     * {@link CompositeAgent#addContext(net.xqhs.flash.core.Entity.EntityProxy)} and
     * its host {@link Node} context via
     * {@link CompositeAgent#addGeneralContext(net.xqhs.flash.core.Entity.EntityProxy)},
     * installs
     * {@link SimpleLocalMessaging} alongside the domain-specific
     * {@link AgentShard}, and registers the agent in the
     * node.
     *
     * @param node
     *                    - host {@link Node} managing the agent's lifecycle.
     * @param pylon
     *                    - {@link LocalPylon} providing local in-memory message
     *                    routing.
     * @param agentName
     *                    - unique entity name assigned to the agent.
     * @param domainShard
     *                    - domain-specific {@link AgentShard} implementing the
     *                    agent's role.
     * @return the configured and registered {@link CompositeAgent} instance.
     */
    public static CompositeAgent createAndRegisterAgent(
            Node node,
            LocalPylon pylon,
            String agentName,
            AgentShard domainShard) {
        CompositeAgent agent = new CompositeAgent(createParameterMap(agentName));
        agent.addContext(pylon.asContext());
        agent.addGeneralContext(node.asContext());
        SimpleLocalMessaging messagingShard = new SimpleLocalMessaging();
        messagingShard.configure(new MultiTreeMap());
        agent.addShard(messagingShard);
        agent.addShard(domainShard);
        node.registerEntity("agent", agent, agent.getName());
        return agent;
    }

    /**
     * Builds a FLASH-MAS {@link MultiTreeMap} parameter tree populated with
     * <code>name</code> and optional key-value
     * pairs.
     *
     * @param entityName
     *                       - entity name stored under the <code>name</code> key.
     * @param extraKeyValues
     *                       - alternating key and value strings added to the
     *                       parameter map.
     * @return the populated {@link MultiTreeMap} parameter object.
     */
    public static MultiTreeMap createParameterMap(String entityName, String... extraKeyValues) {
        MultiTreeMap parameterMap = new MultiTreeMap();
        parameterMap.addSingleValue("name", entityName);
        for (int i = 0; i + 1 < extraKeyValues.length; i += 2) {
            parameterMap.addSingleValue(extraKeyValues[i], extraKeyValues[i + 1]);
        }
        return parameterMap;
    }

    /**
     * Serializes an object into its JSON string representation.
     *
     * @param value
     *            - value or model object to serialize.
     * @return the serialized JSON string.
     * @throws IllegalStateException
     *             if Jackson fails to serialize the value.
     */
    public static String toJson(Object value) {
        try {
            return OBJECT_MAPPER.writeValueAsString(value);
        } catch (IOException exception) {
            throw new IllegalStateException("JSON serialization failed", exception);
        }
    }

    /**
     * Deserializes a JSON string into an instance of the target class.
     *
     * @param <T>
     *            - target Java type.
     * @param json
     *            - JSON string payload to parse.
     * @param targetType
     *            - target class descriptor.
     * @return the deserialized instance of <code>targetType</code>.
     * @throws IllegalStateException
     *             if Jackson fails to parse the JSON into the target type.
     */
    public static <T> T fromJson(String json, Class<T> targetType) {
        try {
            return OBJECT_MAPPER.readValue(json, targetType);
        } catch (IOException exception) {
            throw new IllegalStateException("JSON deserialization failed for " + targetType.getSimpleName(), exception);
        }
    }
}
