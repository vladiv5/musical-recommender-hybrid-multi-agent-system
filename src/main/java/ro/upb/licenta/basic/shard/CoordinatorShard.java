package ro.upb.licenta.basic.shard;

import net.xqhs.flash.core.agent.AgentEvent;
import net.xqhs.flash.core.agent.AgentWave;
import net.xqhs.flash.core.shard.AgentShardDesignation;
import net.xqhs.flash.core.shard.AgentShardGeneral;
import ro.upb.licenta.basic.llm.LlmClient;
import ro.upb.licenta.basic.model.CatalogRequest;
import ro.upb.licenta.basic.model.LlmParseResponse;
import ro.upb.licenta.basic.model.QueryResult;
import ro.upb.licenta.basic.util.Utils;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Hybrid coordinator shard (<code>Agent 1</code>) that translates natural-language queries via {@link LlmClient} and
 * orchestrates the FLASH-MAS workflow using {@link AgentWave} messages.
 * <p>
 * It dispatches a {@link CatalogRequest} to <code>CatalogAgent</code> and blocks synchronously in
 * {@link #query(String, boolean)} until <code>PolicyAgent</code> replies with a {@link QueryResult}.
 */
public class CoordinatorShard extends AgentShardGeneral {
    /**
     * Client used to invoke the Python LLM sidecar for natural-language parsing.
     */
    private final LlmClient llmClient;
    /**
     * Future completed asynchronously when <code>PolicyAgent</code> delivers the final decision wave.
     */
    private volatile CompletableFuture<QueryResult> pendingReply;

    /**
     * Creates a {@link CoordinatorShard} registered under the custom shard designation <code>"coordinator"</code>.
     *
     * @param llmClient
     *            - {@link LlmClient} implementation used to parse user queries.
     */
    public CoordinatorShard(LlmClient llmClient) {
        super(AgentShardDesignation.customShard("coordinator"));
        this.llmClient = llmClient;
    }

    /**
     * Handles incoming agent events; upon receiving an {@link AgentEvent.AgentEventType#AGENT_WAVE} from
     * <code>PolicyAgent</code>, deserializes the {@link QueryResult} and completes {@link #pendingReply}.
     *
     * @param event
     *            - event delivered to this shard by the host {@link net.xqhs.flash.core.composite.CompositeAgent}.
     */
    @Override
    public void signalAgentEvent(AgentEvent event) {
        super.signalAgentEvent(event);
        if (event.getType() == AgentEvent.AgentEventType.AGENT_WAVE) {
            AgentWave wave = (AgentWave) event;
            System.out.println("[STEP 6] CoordinatorAgent <--[AgentWave: DECISION]-- PolicyAgent");
            CompletableFuture<QueryResult> replyFuture = pendingReply;
            if (replyFuture != null) {
                replyFuture.complete(Utils.fromJson(wave.getContent(), QueryResult.class));
            }
        }
    }

    /**
     * Executes Steps 1 to 3 and waits up to 15 seconds for Step 6: parses <code>userPrompt</code> via {@link LlmClient},
     * sends an {@link AgentWave} request to <code>CatalogAgent</code>, and blocks until <code>PolicyAgent</code>
     * returns the final {@link QueryResult}.
     *
     * @param userPrompt
     *            - natural-language music query from the user.
     * @param showPrompt
     *            - <code>true</code> to print the full LLM system prompt to standard output.
     * @return the final {@link QueryResult} produced by <code>PolicyAgent</code>.
     * @throws IllegalStateException
     *             if waiting for the <code>PolicyAgent</code> decision times out or is interrupted.
     */
    public QueryResult query(String userPrompt, boolean showPrompt) {
        System.out.println("\n[STEP 1] User -> CoordinatorAgent (natural language query)");
        System.out.println("  Query: \"" + userPrompt + "\"");

        LlmParseResponse parseResponse = llmClient.parseQuery(userPrompt);
        System.out.println("\n[STEP 2] CoordinatorAgent <-> Local LLM Python (" + parseResponse.getModel()
                + ", mode=" + parseResponse.getMode() + ", latency=" + parseResponse.getLatencyMs() + " ms)");
        if (showPrompt) {
            System.out.println("  System prompt:\n    "
                    + parseResponse.getSystemPrompt().trim().replace("\n", "\n    "));
        }
        System.out.println("  JSON produced by LLM: " + parseResponse.getRawResponse());

        CatalogRequest catalogRequest = new CatalogRequest(parseResponse.getFilter(), getAgent().getEntityName());
        System.out.println("\n[STEP 3] CoordinatorAgent --[AgentWave: REQUEST]--> CatalogAgent");
        System.out.println("  Payload: " + Utils.toJson(catalogRequest.getFilter()));

        CompletableFuture<QueryResult> replyFuture = new CompletableFuture<>();
        pendingReply = replyFuture;
        sendMessageFromShard(new AgentWave(Utils.toJson(catalogRequest), "CatalogAgent", "catalog"));

        try {
            return replyFuture.get(15, TimeUnit.SECONDS);
        } catch (Exception exception) {
            throw new IllegalStateException("Timeout waiting for PolicyAgent decision", exception);
        } finally {
            pendingReply = null;
        }
    }
}
