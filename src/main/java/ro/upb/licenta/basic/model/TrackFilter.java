package ro.upb.licenta.basic.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Structured music query filter covering all filterable attributes of the SQLite <code>tracks</code> catalog as
 * exact substrings, numeric bounds, or policy flags.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TrackFilter {
    /**
     * Track title substring to match, or <code>null</code> if unspecified.
     */
    private String title;
    /**
     * Performing artist substring to match, or <code>null</code> if unspecified.
     */
    private String artist;
    /**
     * Artist name substring to exclude during policy evaluation, or <code>null</code> if unspecified.
     */
    @JsonProperty("exclude_artist")
    private String excludeArtist;
    /**
     * Music genre substring to match, or <code>null</code> if unspecified.
     */
    private String genre;
    /**
     * Minimum track duration in seconds, or <code>null</code> if unspecified.
     */
    @JsonProperty("min_duration_seconds")
    private Integer minDurationSeconds;
    /**
     * Maximum track duration in seconds, or <code>null</code> if unspecified.
     */
    @JsonProperty("max_duration_seconds")
    private Integer maxDurationSeconds;
    /**
     * Minimum tempo in beats per minute, or <code>null</code> if unspecified.
     */
    @JsonProperty("min_bpm")
    private Integer minBpm;
    /**
     * Maximum tempo in beats per minute, or <code>null</code> if unspecified.
     */
    @JsonProperty("max_bpm")
    private Integer maxBpm;
    /**
     * Minimum energy audio feature in <code>[0.0, 1.0]</code>, or <code>null</code> if unspecified.
     */
    @JsonProperty("min_energy")
    private Double minEnergy;
    /**
     * Maximum energy audio feature in <code>[0.0, 1.0]</code>, or <code>null</code> if unspecified.
     */
    @JsonProperty("max_energy")
    private Double maxEnergy;
    /**
     * Minimum valence (mood positivity) in <code>[0.0, 1.0]</code>, or <code>null</code> if unspecified.
     */
    @JsonProperty("min_valence")
    private Double minValence;
    /**
     * Maximum valence (mood positivity) in <code>[0.0, 1.0]</code>, or <code>null</code> if unspecified.
     */
    @JsonProperty("max_valence")
    private Double maxValence;
    /**
     * Minimum danceability in <code>[0.0, 1.0]</code>, or <code>null</code> if unspecified.
     */
    @JsonProperty("min_danceability")
    private Double minDanceability;
    /**
     * Maximum danceability in <code>[0.0, 1.0]</code>, or <code>null</code> if unspecified.
     */
    @JsonProperty("max_danceability")
    private Double maxDanceability;
    /**
     * Minimum Spotify popularity score in <code>[0, 100]</code>, or <code>null</code> if unspecified.
     */
    @JsonProperty("min_popularity")
    private Integer minPopularity;
    /**
     * Maximum Spotify popularity score in <code>[0, 100]</code>, or <code>null</code> if unspecified.
     */
    @JsonProperty("max_popularity")
    private Integer maxPopularity;
    /**
     * Whether explicit tracks are permitted (<code>true</code>) or rejected (<code>false</code> or <code>null</code>).
     */
    @JsonProperty("allow_explicit")
    private Boolean allowExplicit;
    /**
     * Requested number of final accepted tracks.
     */
    private int limit;

    /**
     * Creates an empty {@link TrackFilter} instance for JSON deserialization or incremental setter configuration.
     */
    public TrackFilter() {
    }

    /**
     * @return track title substring filter, or <code>null</code>.
     */
    public String getTitle() {
        return title;
    }

    /**
     * @param title
     *            - track title substring filter, or <code>null</code>.
     */
    public void setTitle(String title) {
        this.title = title;
    }

    /**
     * @return performing artist substring filter, or <code>null</code>.
     */
    public String getArtist() {
        return artist;
    }

    /**
     * @param artist
     *            - performing artist substring filter, or <code>null</code>.
     */
    public void setArtist(String artist) {
        this.artist = artist;
    }

    /**
     * @return artist substring to exclude during policy checks, or <code>null</code>.
     */
    public String getExcludeArtist() {
        return excludeArtist;
    }

    /**
     * @param excludeArtist
     *            - artist substring to exclude during policy checks, or <code>null</code>.
     */
    public void setExcludeArtist(String excludeArtist) {
        this.excludeArtist = excludeArtist;
    }

    /**
     * @return music genre substring filter, or <code>null</code>.
     */
    public String getGenre() {
        return genre;
    }

    /**
     * @param genre
     *            - music genre substring filter, or <code>null</code>.
     */
    public void setGenre(String genre) {
        this.genre = genre;
    }

    /**
     * @return minimum duration in seconds, or <code>null</code>.
     */
    public Integer getMinDurationSeconds() {
        return minDurationSeconds;
    }

    /**
     * @param minDurationSeconds
     *            - minimum duration in seconds, or <code>null</code>.
     */
    public void setMinDurationSeconds(Integer minDurationSeconds) {
        this.minDurationSeconds = minDurationSeconds;
    }

    /**
     * @return maximum duration in seconds, or <code>null</code>.
     */
    public Integer getMaxDurationSeconds() {
        return maxDurationSeconds;
    }

    /**
     * @param maxDurationSeconds
     *            - maximum duration in seconds, or <code>null</code>.
     */
    public void setMaxDurationSeconds(Integer maxDurationSeconds) {
        this.maxDurationSeconds = maxDurationSeconds;
    }

    /**
     * @return minimum tempo in beats per minute, or <code>null</code>.
     */
    public Integer getMinBpm() {
        return minBpm;
    }

    /**
     * @param minBpm
     *            - minimum tempo in beats per minute, or <code>null</code>.
     */
    public void setMinBpm(Integer minBpm) {
        this.minBpm = minBpm;
    }

    /**
     * @return maximum tempo in beats per minute, or <code>null</code>.
     */
    public Integer getMaxBpm() {
        return maxBpm;
    }

    /**
     * @param maxBpm
     *            - maximum tempo in beats per minute, or <code>null</code>.
     */
    public void setMaxBpm(Integer maxBpm) {
        this.maxBpm = maxBpm;
    }

    /**
     * @return minimum energy threshold in <code>[0.0, 1.0]</code>, or <code>null</code>.
     */
    public Double getMinEnergy() {
        return minEnergy;
    }

    /**
     * @param minEnergy
     *            - minimum energy threshold in <code>[0.0, 1.0]</code>, or <code>null</code>.
     */
    public void setMinEnergy(Double minEnergy) {
        this.minEnergy = minEnergy;
    }

    /**
     * @return maximum energy threshold in <code>[0.0, 1.0]</code>, or <code>null</code>.
     */
    public Double getMaxEnergy() {
        return maxEnergy;
    }

    /**
     * @param maxEnergy
     *            - maximum energy threshold in <code>[0.0, 1.0]</code>, or <code>null</code>.
     */
    public void setMaxEnergy(Double maxEnergy) {
        this.maxEnergy = maxEnergy;
    }

    /**
     * @return minimum valence threshold in <code>[0.0, 1.0]</code>, or <code>null</code>.
     */
    public Double getMinValence() {
        return minValence;
    }

    /**
     * @param minValence
     *            - minimum valence threshold in <code>[0.0, 1.0]</code>, or <code>null</code>.
     */
    public void setMinValence(Double minValence) {
        this.minValence = minValence;
    }

    /**
     * @return maximum valence threshold in <code>[0.0, 1.0]</code>, or <code>null</code>.
     */
    public Double getMaxValence() {
        return maxValence;
    }

    /**
     * @param maxValence
     *            - maximum valence threshold in <code>[0.0, 1.0]</code>, or <code>null</code>.
     */
    public void setMaxValence(Double maxValence) {
        this.maxValence = maxValence;
    }

    /**
     * @return minimum danceability threshold in <code>[0.0, 1.0]</code>, or <code>null</code>.
     */
    public Double getMinDanceability() {
        return minDanceability;
    }

    /**
     * @param minDanceability
     *            - minimum danceability threshold in <code>[0.0, 1.0]</code>, or <code>null</code>.
     */
    public void setMinDanceability(Double minDanceability) {
        this.minDanceability = minDanceability;
    }

    /**
     * @return maximum danceability threshold in <code>[0.0, 1.0]</code>, or <code>null</code>.
     */
    public Double getMaxDanceability() {
        return maxDanceability;
    }

    /**
     * @param maxDanceability
     *            - maximum danceability threshold in <code>[0.0, 1.0]</code>, or <code>null</code>.
     */
    public void setMaxDanceability(Double maxDanceability) {
        this.maxDanceability = maxDanceability;
    }

    /**
     * @return minimum Spotify popularity in <code>[0, 100]</code>, or <code>null</code>.
     */
    public Integer getMinPopularity() {
        return minPopularity;
    }

    /**
     * @param minPopularity
     *            - minimum Spotify popularity in <code>[0, 100]</code>, or <code>null</code>.
     */
    public void setMinPopularity(Integer minPopularity) {
        this.minPopularity = minPopularity;
    }

    /**
     * @return maximum Spotify popularity in <code>[0, 100]</code>, or <code>null</code>.
     */
    public Integer getMaxPopularity() {
        return maxPopularity;
    }

    /**
     * @param maxPopularity
     *            - maximum Spotify popularity in <code>[0, 100]</code>, or <code>null</code>.
     */
    public void setMaxPopularity(Integer maxPopularity) {
        this.maxPopularity = maxPopularity;
    }

    /**
     * @return <code>true</code> if explicit tracks are permitted, <code>false</code> or <code>null</code> otherwise.
     */
    public Boolean getAllowExplicit() {
        return allowExplicit;
    }

    /**
     * @param allowExplicit
     *            - whether explicit tracks are permitted.
     */
    public void setAllowExplicit(Boolean allowExplicit) {
        this.allowExplicit = allowExplicit;
    }

    /**
     * @return requested number of final accepted tracks.
     */
    public int getLimit() {
        return limit;
    }

    /**
     * @param limit
     *            - requested number of final accepted tracks.
     */
    public void setLimit(int limit) {
        this.limit = limit;
    }
}
