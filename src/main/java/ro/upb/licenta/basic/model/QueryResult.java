package ro.upb.licenta.basic.model;

import java.util.List;

/**
 * Final decision payload returned by <code>PolicyAgent</code> to <code>CoordinatorAgent</code>.
 */
public class QueryResult {
    /**
     * Validated {@link TrackFilter} applied during catalog retrieval and policy enforcement.
     */
    private TrackFilter validatedFilter;
    /**
     * Ordered list of accepted {@link Track} items.
     */
    private List<Track> selectedTracks;
    /**
     * Trace of <code>ACCEPT</code> and <code>REJECT</code> evaluations for each inspected candidate.
     */
    private List<DecisionItem> decisions;
    /**
     * Total number of candidates supplied by <code>CatalogAgent</code>.
     */
    private int candidateCount;
    /**
     * Human-readable decision summary.
     */
    private String summary;

    /**
     * Creates an empty {@link QueryResult} for Jackson deserialization.
     */
    public QueryResult() {
    }

    /**
     * Creates a {@link QueryResult}.
     *
     * @param validatedFilter
     *            - validated {@link TrackFilter}.
     * @param selectedTracks
     *            - ordered list of accepted {@link Track} items.
     * @param decisions
     *            - trace of <code>ACCEPT</code> and <code>REJECT</code> evaluations.
     * @param candidateCount
     *            - total number of candidates supplied by <code>CatalogAgent</code>.
     * @param summary
     *            - human-readable decision summary.
     */
    public QueryResult(
            TrackFilter validatedFilter,
            List<Track> selectedTracks,
            List<DecisionItem> decisions,
            int candidateCount,
            String summary) {
        this.validatedFilter = validatedFilter;
        this.selectedTracks = selectedTracks;
        this.decisions = decisions;
        this.candidateCount = candidateCount;
        this.summary = summary;
    }

    /**
     * @return validated {@link TrackFilter}.
     */
    public TrackFilter getValidatedFilter() {
        return validatedFilter;
    }

    /**
     * @param validatedFilter
     *            - validated {@link TrackFilter}.
     */
    public void setValidatedFilter(TrackFilter validatedFilter) {
        this.validatedFilter = validatedFilter;
    }

    /**
     * @return ordered list of accepted {@link Track} items.
     */
    public List<Track> getSelectedTracks() {
        return selectedTracks;
    }

    /**
     * @param selectedTracks
     *            - ordered list of accepted {@link Track} items.
     */
    public void setSelectedTracks(List<Track> selectedTracks) {
        this.selectedTracks = selectedTracks;
    }

    /**
     * @return list of per-candidate {@link DecisionItem} entries.
     */
    public List<DecisionItem> getDecisions() {
        return decisions;
    }

    /**
     * @param decisions
     *            - list of per-candidate {@link DecisionItem} entries.
     */
    public void setDecisions(List<DecisionItem> decisions) {
        this.decisions = decisions;
    }

    /**
     * @return total number of candidates evaluated from <code>CatalogAgent</code>.
     */
    public int getCandidateCount() {
        return candidateCount;
    }

    /**
     * @param candidateCount
     *            - total number of candidates evaluated from <code>CatalogAgent</code>.
     */
    public void setCandidateCount(int candidateCount) {
        this.candidateCount = candidateCount;
    }

    /**
     * @return human-readable decision summary.
     */
    public String getSummary() {
        return summary;
    }

    /**
     * @param summary
     *            - human-readable decision summary.
     */
    public void setSummary(String summary) {
        this.summary = summary;
    }
}
