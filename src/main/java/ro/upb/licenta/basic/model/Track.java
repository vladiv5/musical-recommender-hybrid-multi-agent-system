package ro.upb.licenta.basic.model;

/**
 * Real Spotify track entity retrieved from the SQLite catalog.
 */
public class Track {
    /**
     * Unique Spotify track identifier.
     */
    private String id;
    /**
     * Track title.
     */
    private String title;
    /**
     * Performing artist(s) string.
     */
    private String artist;
    /**
     * Catalog genre label.
     */
    private String genre;
    /**
     * Track duration in seconds.
     */
    private int durationSeconds;
    /**
     * Tempo in beats per minute.
     */
    private int bpm;
    /**
     * Spotify energy audio feature in <code>[0.0, 1.0]</code>.
     */
    private double energy;
    /**
     * Spotify valence audio feature in <code>[0.0, 1.0]</code>.
     */
    private double valence;
    /**
     * Spotify danceability audio feature in <code>[0.0, 1.0]</code>.
     */
    private double danceability;
    /**
     * Spotify popularity score in <code>[0, 100]</code>.
     */
    private int popularity;
    /**
     * <code>true</code> if the track is marked as explicit, <code>false</code> otherwise.
     */
    private boolean explicit;

    /**
     * Creates an empty {@link Track} for Jackson deserialization.
     */
    public Track() {
    }

    /**
     * Creates a fully initialized {@link Track}.
     *
     * @param id
     *            - unique Spotify track identifier.
     * @param title
     *            - track title.
     * @param artist
     *            - performing artist(s) string.
     * @param genre
     *            - catalog genre label.
     * @param durationSeconds
     *            - track duration in seconds.
     * @param bpm
     *            - tempo in beats per minute.
     * @param energy
     *            - Spotify energy score in <code>[0.0, 1.0]</code>.
     * @param valence
     *            - Spotify valence score in <code>[0.0, 1.0]</code>.
     * @param danceability
     *            - Spotify danceability score in <code>[0.0, 1.0]</code>.
     * @param popularity
     *            - Spotify popularity score in <code>[0, 100]</code>.
     * @param explicit
     *            - explicit flag.
     */
    public Track(
            String id,
            String title,
            String artist,
            String genre,
            int durationSeconds,
            int bpm,
            double energy,
            double valence,
            double danceability,
            int popularity,
            boolean explicit) {
        this.id = id;
        this.title = title;
        this.artist = artist;
        this.genre = genre;
        this.durationSeconds = durationSeconds;
        this.bpm = bpm;
        this.energy = energy;
        this.valence = valence;
        this.danceability = danceability;
        this.popularity = popularity;
        this.explicit = explicit;
    }

    /**
     * @return unique Spotify track identifier.
     */
    public String getId() {
        return id;
    }

    /**
     * @param id
     *            - unique Spotify track identifier.
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * @return track title.
     */
    public String getTitle() {
        return title;
    }

    /**
     * @param title
     *            - track title.
     */
    public void setTitle(String title) {
        this.title = title;
    }

    /**
     * @return performing artist(s) string.
     */
    public String getArtist() {
        return artist;
    }

    /**
     * @param artist
     *            - performing artist(s) string.
     */
    public void setArtist(String artist) {
        this.artist = artist;
    }

    /**
     * @return catalog genre label.
     */
    public String getGenre() {
        return genre;
    }

    /**
     * @param genre
     *            - catalog genre label.
     */
    public void setGenre(String genre) {
        this.genre = genre;
    }

    /**
     * @return track duration in seconds.
     */
    public int getDurationSeconds() {
        return durationSeconds;
    }

    /**
     * @param durationSeconds
     *            - track duration in seconds.
     */
    public void setDurationSeconds(int durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    /**
     * @return tempo in beats per minute.
     */
    public int getBpm() {
        return bpm;
    }

    /**
     * @param bpm
     *            - tempo in beats per minute.
     */
    public void setBpm(int bpm) {
        this.bpm = bpm;
    }

    /**
     * @return Spotify energy score in <code>[0.0, 1.0]</code>.
     */
    public double getEnergy() {
        return energy;
    }

    /**
     * @param energy
     *            - Spotify energy score in <code>[0.0, 1.0]</code>.
     */
    public void setEnergy(double energy) {
        this.energy = energy;
    }

    /**
     * @return Spotify valence score in <code>[0.0, 1.0]</code>.
     */
    public double getValence() {
        return valence;
    }

    /**
     * @param valence
     *            - Spotify valence score in <code>[0.0, 1.0]</code>.
     */
    public void setValence(double valence) {
        this.valence = valence;
    }

    /**
     * @return Spotify danceability score in <code>[0.0, 1.0]</code>.
     */
    public double getDanceability() {
        return danceability;
    }

    /**
     * @param danceability
     *            - Spotify danceability score in <code>[0.0, 1.0]</code>.
     */
    public void setDanceability(double danceability) {
        this.danceability = danceability;
    }

    /**
     * @return Spotify popularity score in <code>[0, 100]</code>.
     */
    public int getPopularity() {
        return popularity;
    }

    /**
     * @param popularity
     *            - Spotify popularity score in <code>[0, 100]</code>.
     */
    public void setPopularity(int popularity) {
        this.popularity = popularity;
    }

    /**
     * @return <code>true</code> if marked explicit, <code>false</code> otherwise.
     */
    public boolean isExplicit() {
        return explicit;
    }

    /**
     * @param explicit
     *            - explicit flag.
     */
    public void setExplicit(boolean explicit) {
        this.explicit = explicit;
    }
}
