package ro.upb.licenta.basic.model;

/**
 * Message payload sent by <code>CoordinatorAgent</code> to <code>CatalogAgent</code> requesting candidate tracks.
 */
public class CatalogRequest {
    /**
     * Unvalidated {@link TrackFilter} extracted by the language model.
     */
    private TrackFilter filter;
    /**
     * Entity name of the coordinator agent awaiting the final decision.
     */
    private String replyTo;

    /**
     * Creates an empty {@link CatalogRequest} for Jackson deserialization.
     */
    public CatalogRequest() {
    }

    /**
     * Creates a {@link CatalogRequest}.
     *
     * @param filter
     *            - unvalidated {@link TrackFilter} produced by the LLM.
     * @param replyTo
     *            - entity name of the coordinator agent awaiting the final decision.
     */
    public CatalogRequest(TrackFilter filter, String replyTo) {
        this.filter = filter;
        this.replyTo = replyTo;
    }

    /**
     * @return unvalidated {@link TrackFilter}.
     */
    public TrackFilter getFilter() {
        return filter;
    }

    /**
     * @param filter
     *            - unvalidated {@link TrackFilter}.
     */
    public void setFilter(TrackFilter filter) {
        this.filter = filter;
    }

    /**
     * @return coordinator agent name expecting the final decision.
     */
    public String getReplyTo() {
        return replyTo;
    }

    /**
     * @param replyTo
     *            - coordinator agent name expecting the final decision.
     */
    public void setReplyTo(String replyTo) {
        this.replyTo = replyTo;
    }
}
