package ro.upb.licenta.basic.model;

/**
 * Per-candidate audit entry produced during deterministic policy evaluation.
 */
public class DecisionItem {
    /**
     * Title of the evaluated track.
     */
    private String trackTitle;
    /**
     * Artist of the evaluated track.
     */
    private String artist;
    /**
     * Decision outcome, either <code>ACCEPT</code> or <code>REJECT</code>.
     */
    private String verdict;
    /**
     * Rule-based explanation for the verdict.
     */
    private String reason;

    /**
     * Creates an empty {@link DecisionItem} for Jackson deserialization.
     */
    public DecisionItem() {
    }

    /**
     * Creates a {@link DecisionItem}.
     *
     * @param trackTitle
     *            - evaluated track title.
     * @param artist
     *            - evaluated track artist.
     * @param verdict
     *            - decision outcome (<code>ACCEPT</code> or <code>REJECT</code>).
     * @param reason
     *            - rule-based explanation for the verdict.
     */
    public DecisionItem(String trackTitle, String artist, String verdict, String reason) {
        this.trackTitle = trackTitle;
        this.artist = artist;
        this.verdict = verdict;
        this.reason = reason;
    }

    /**
     * @return evaluated track title.
     */
    public String getTrackTitle() {
        return trackTitle;
    }

    /**
     * @param trackTitle
     *            - evaluated track title.
     */
    public void setTrackTitle(String trackTitle) {
        this.trackTitle = trackTitle;
    }

    /**
     * @return evaluated track artist.
     */
    public String getArtist() {
        return artist;
    }

    /**
     * @param artist
     *            - evaluated track artist.
     */
    public void setArtist(String artist) {
        this.artist = artist;
    }

    /**
     * @return decision outcome (<code>ACCEPT</code> or <code>REJECT</code>).
     */
    public String getVerdict() {
        return verdict;
    }

    /**
     * @param verdict
     *            - decision outcome (<code>ACCEPT</code> or <code>REJECT</code>).
     */
    public void setVerdict(String verdict) {
        this.verdict = verdict;
    }

    /**
     * @return rule-based explanation for the verdict.
     */
    public String getReason() {
        return reason;
    }

    /**
     * @param reason
     *            - rule-based explanation for the verdict.
     */
    public void setReason(String reason) {
        this.reason = reason;
    }
}
