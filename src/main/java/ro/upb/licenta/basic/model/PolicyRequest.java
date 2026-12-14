package ro.upb.licenta.basic.model;

import java.util.List;

/**
 * Message payload sent by <code>CatalogAgent</code> to <code>PolicyAgent</code> proposing real catalog candidates.
 */
public class PolicyRequest {
    /**
     * Bounds-checked and normalized {@link TrackFilter}.
     */
    private TrackFilter validatedFilter;
    /**
     * Real candidate {@link Track} rows retrieved from SQLite.
     */
    private List<Track> candidates;
    /**
     * Entity name of the coordinator agent awaiting the final decision.
     */
    private String replyTo;
    /**
     * Human-readable summary of filter validation and SQLite fetch count.
     */
    private String catalogNote;

    /**
     * Creates an empty {@link PolicyRequest} for Jackson deserialization.
     */
    public PolicyRequest() {
    }

    /**
     * Creates a {@link PolicyRequest}.
     *
     * @param validatedFilter
     *            - bounds-checked and normalized {@link TrackFilter}.
     * @param candidates
     *            - real candidate {@link Track} instances fetched from SQLite.
     * @param replyTo
     *            - entity name of the coordinator agent awaiting the final decision.
     * @param catalogNote
     *            - summary of filter validation and candidate retrieval.
     */
    public PolicyRequest(TrackFilter validatedFilter, List<Track> candidates, String replyTo, String catalogNote) {
        this.validatedFilter = validatedFilter;
        this.candidates = candidates;
        this.replyTo = replyTo;
        this.catalogNote = catalogNote;
    }

    /**
     * @return bounds-checked {@link TrackFilter}.
     */
    public TrackFilter getValidatedFilter() {
        return validatedFilter;
    }

    /**
     * @param validatedFilter
     *            - bounds-checked {@link TrackFilter}.
     */
    public void setValidatedFilter(TrackFilter validatedFilter) {
        this.validatedFilter = validatedFilter;
    }

    /**
     * @return list of candidate {@link Track} items from SQLite.
     */
    public List<Track> getCandidates() {
        return candidates;
    }

    /**
     * @param candidates
     *            - list of candidate {@link Track} items from SQLite.
     */
    public void setCandidates(List<Track> candidates) {
        this.candidates = candidates;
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

    /**
     * @return human-readable catalog retrieval summary.
     */
    public String getCatalogNote() {
        return catalogNote;
    }

    /**
     * @param catalogNote
     *            - human-readable catalog retrieval summary.
     */
    public void setCatalogNote(String catalogNote) {
        this.catalogNote = catalogNote;
    }
}
