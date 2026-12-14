package ro.upb.licenta.basic.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Full response envelope returned by the Python LLM sidecar <code>/parse</code> endpoint, pairing the parsed
 * {@link TrackFilter} with execution telemetry for tracing.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class LlmParseResponse {
    /**
     * Structured music filter parsed from the user's natural-language prompt.
     */
    private TrackFilter filter;
    /**
     * Model identifier used for parsing (e.g., <code>qwen2.5:7b</code> or <code>mock-qwen2.5:7b</code>).
     */
    private String model;
    /**
     * Sidecar execution mode (<code>ollama</code> or <code>mock</code>).
     */
    private String mode;
    /**
     * Round-trip LLM inference latency in milliseconds.
     */
    @JsonProperty("latency_ms")
    private long latencyMs;
    /**
     * System prompt sent to the language model.
     */
    @JsonProperty("system_prompt")
    private String systemPrompt;
    /**
     * Raw JSON string produced by the language model.
     */
    @JsonProperty("raw_response")
    private String rawResponse;

    /**
     * Creates an empty {@link LlmParseResponse} for Jackson deserialization.
     */
    public LlmParseResponse() {
    }

    /**
     * Creates a fully initialized {@link LlmParseResponse}.
     *
     * @param filter
     *            - structured {@link TrackFilter} parsed from the user prompt.
     * @param model
     *            - model identifier used for parsing.
     * @param mode
     *            - sidecar execution mode.
     * @param latencyMs
     *            - inference latency in milliseconds.
     * @param systemPrompt
     *            - system prompt sent to the language model.
     * @param rawResponse
     *            - raw JSON string produced by the model.
     */
    public LlmParseResponse(
            TrackFilter filter,
            String model,
            String mode,
            long latencyMs,
            String systemPrompt,
            String rawResponse) {
        this.filter = filter;
        this.model = model;
        this.mode = mode;
        this.latencyMs = latencyMs;
        this.systemPrompt = systemPrompt;
        this.rawResponse = rawResponse;
    }

    /**
     * @return parsed {@link TrackFilter}.
     */
    public TrackFilter getFilter() {
        return filter;
    }

    /**
     * @param filter
     *            - parsed {@link TrackFilter}.
     */
    public void setFilter(TrackFilter filter) {
        this.filter = filter;
    }

    /**
     * @return model identifier used for parsing.
     */
    public String getModel() {
        return model;
    }

    /**
     * @param model
     *            - model identifier used for parsing.
     */
    public void setModel(String model) {
        this.model = model;
    }

    /**
     * @return sidecar execution mode.
     */
    public String getMode() {
        return mode;
    }

    /**
     * @param mode
     *            - sidecar execution mode.
     */
    public void setMode(String mode) {
        this.mode = mode;
    }

    /**
     * @return inference latency in milliseconds.
     */
    public long getLatencyMs() {
        return latencyMs;
    }

    /**
     * @param latencyMs
     *            - inference latency in milliseconds.
     */
    public void setLatencyMs(long latencyMs) {
        this.latencyMs = latencyMs;
    }

    /**
     * @return system prompt sent to the language model.
     */
    public String getSystemPrompt() {
        return systemPrompt;
    }

    /**
     * @param systemPrompt
     *            - system prompt sent to the language model.
     */
    public void setSystemPrompt(String systemPrompt) {
        this.systemPrompt = systemPrompt;
    }

    /**
     * @return raw JSON string produced by the language model.
     */
    public String getRawResponse() {
        return rawResponse;
    }

    /**
     * @param rawResponse
     *            - raw JSON string produced by the language model.
     */
    public void setRawResponse(String rawResponse) {
        this.rawResponse = rawResponse;
    }
}
