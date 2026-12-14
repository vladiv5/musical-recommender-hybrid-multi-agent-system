package ro.upb.licenta.basic.shard;

import net.xqhs.flash.core.agent.AgentEvent;
import net.xqhs.flash.core.agent.AgentWave;
import net.xqhs.flash.core.shard.AgentShardDesignation;
import net.xqhs.flash.core.shard.AgentShardGeneral;
import ro.upb.licenta.basic.model.CatalogRequest;
import ro.upb.licenta.basic.model.PolicyRequest;
import ro.upb.licenta.basic.model.Track;
import ro.upb.licenta.basic.model.TrackFilter;
import ro.upb.licenta.basic.util.Utils;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Classical deterministic retrieval shard (<code>Agent 2</code>, zero LLM calls) that validates and clamps filter
 * bounds, queries the SQLite Spotify catalog for real candidate tracks, and forwards them to <code>PolicyAgent</code>.
 */
public class CatalogShard extends AgentShardGeneral {
    /**
     * SQLite JDBC connection URL pointing to the track catalog database.
     */
    private final String jdbcUrl;

    /**
     * Creates a {@link CatalogShard} registered under the custom shard designation <code>"catalog"</code>.
     *
     * @param databasePath
     *            - filesystem path to the SQLite database containing the <code>tracks</code> table.
     */
    public CatalogShard(Path databasePath) {
        super(AgentShardDesignation.customShard("catalog"));
        this.jdbcUrl = "jdbc:sqlite:" + databasePath.toAbsolutePath();
    }

    /**
     * Handles incoming {@link AgentEvent.AgentEventType#AGENT_WAVE} requests from <code>CoordinatorAgent</code>,
     * validates the requested {@link TrackFilter}, fetches up to <code>limit * 4</code> candidates from SQLite,
     * and dispatches a {@link PolicyRequest} wave to <code>PolicyAgent</code>.
     *
     * @param event
     *            - event delivered to this shard by the host {@link net.xqhs.flash.core.composite.CompositeAgent}.
     */
    @Override
    public void signalAgentEvent(AgentEvent event) {
        super.signalAgentEvent(event);
        if (event.getType() != AgentEvent.AgentEventType.AGENT_WAVE) {
            return;
        }
        AgentWave wave = (AgentWave) event;
        CatalogRequest catalogRequest = Utils.fromJson(wave.getContent(), CatalogRequest.class);

        TrackFilter validatedFilter = validateFilter(catalogRequest.getFilter());
        List<Track> candidates = queryCandidates(validatedFilter, validatedFilter.getLimit() * 4);

        String note = "Validated filter: " + Utils.toJson(validatedFilter) + "; "
                + candidates.size() + " real candidates fetched from SQLite.";
        System.out.println("  CatalogAgent (validation + SQLite): " + note);
        System.out.println("\n[STEP 4] CatalogAgent --[AgentWave: PROPOSE (" + candidates.size() + " candidates)]--> PolicyAgent");

        PolicyRequest policyRequest = new PolicyRequest(
                validatedFilter, candidates, catalogRequest.getReplyTo(), note);
        sendMessageFromShard(new AgentWave(Utils.toJson(policyRequest), "PolicyAgent", "policy"));
    }

    /**
     * Normalizes and clamps raw LLM-produced filter parameters into safe deterministic bounds: <code>limit</code> in
     * <code>[1, 10]</code> (default <code>3</code>), duration in <code>[0, 3600]</code>, BPM in
     * <code>[40, 220]</code>, audio features in <code>[0.0, 1.0]</code>, popularity in <code>[0, 100]</code>,
     * lowercased/trimmed <code>genre</code>, trimmed text fields, and ordered <code>min <= max</code> intervals.
     *
     * @param filter
     *            - raw {@link TrackFilter} received from <code>CoordinatorAgent</code> (or <code>null</code>).
     * @return the validated and normalized {@link TrackFilter}.
     */
    public static TrackFilter validateFilter(TrackFilter filter) {
        TrackFilter source = filter == null ? new TrackFilter() : filter;
        TrackFilter validated = new TrackFilter();

        validated.setTitle(trimToNull(source.getTitle()));
        validated.setArtist(trimToNull(source.getArtist()));
        validated.setExcludeArtist(trimToNull(source.getExcludeArtist()));
        String genre = trimToNull(source.getGenre());
        validated.setGenre(genre == null ? null : genre.toLowerCase(Locale.ROOT));

        Integer minDuration = clampInteger(source.getMinDurationSeconds(), 0, 3600);
        Integer maxDuration = clampInteger(source.getMaxDurationSeconds(), 0, 3600);
        if (minDuration != null && maxDuration != null && minDuration > maxDuration) {
            Integer temporary = minDuration;
            minDuration = maxDuration;
            maxDuration = temporary;
        }
        validated.setMinDurationSeconds(minDuration);
        validated.setMaxDurationSeconds(maxDuration);

        Integer minBpm = clampInteger(source.getMinBpm(), 40, 220);
        Integer maxBpm = clampInteger(source.getMaxBpm(), 40, 220);
        if (minBpm != null && maxBpm != null && minBpm > maxBpm) {
            Integer temporary = minBpm;
            minBpm = maxBpm;
            maxBpm = temporary;
        }
        validated.setMinBpm(minBpm);
        validated.setMaxBpm(maxBpm);

        Double minEnergy = clampUnit(source.getMinEnergy());
        Double maxEnergy = clampUnit(source.getMaxEnergy());
        if (minEnergy != null && maxEnergy != null && minEnergy > maxEnergy) {
            Double temporary = minEnergy;
            minEnergy = maxEnergy;
            maxEnergy = temporary;
        }
        validated.setMinEnergy(minEnergy);
        validated.setMaxEnergy(maxEnergy);

        Double minValence = clampUnit(source.getMinValence());
        Double maxValence = clampUnit(source.getMaxValence());
        if (minValence != null && maxValence != null && minValence > maxValence) {
            Double temporary = minValence;
            minValence = maxValence;
            maxValence = temporary;
        }
        validated.setMinValence(minValence);
        validated.setMaxValence(maxValence);

        Double minDanceability = clampUnit(source.getMinDanceability());
        Double maxDanceability = clampUnit(source.getMaxDanceability());
        if (minDanceability != null && maxDanceability != null && minDanceability > maxDanceability) {
            Double temporary = minDanceability;
            minDanceability = maxDanceability;
            maxDanceability = temporary;
        }
        validated.setMinDanceability(minDanceability);
        validated.setMaxDanceability(maxDanceability);

        Integer minPopularity = clampInteger(source.getMinPopularity(), 0, 100);
        Integer maxPopularity = clampInteger(source.getMaxPopularity(), 0, 100);
        if (minPopularity != null && maxPopularity != null && minPopularity > maxPopularity) {
            Integer temporary = minPopularity;
            minPopularity = maxPopularity;
            maxPopularity = temporary;
        }
        validated.setMinPopularity(minPopularity);
        validated.setMaxPopularity(maxPopularity);

        validated.setAllowExplicit(source.getAllowExplicit());
        validated.setLimit(Math.max(1, Math.min(10, source.getLimit() <= 0 ? 3 : source.getLimit())));
        return validated;
    }

    /**
     * Trims a string and converts blank or <code>null</code> inputs into <code>null</code>.
     *
     * @param value
     *            - input string, or <code>null</code>.
     * @return trimmed non-empty string, or <code>null</code>.
     */
    private static String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    /**
     * Clamps a nullable integer threshold into <code>[minimum, maximum]</code>.
     *
     * @param value
     *            - input threshold, or <code>null</code>.
     * @param minimum
     *            - inclusive lower bound.
     * @param maximum
     *            - inclusive upper bound.
     * @return clamped integer, or <code>null</code> if input was <code>null</code>.
     */
    private static Integer clampInteger(Integer value, int minimum, int maximum) {
        return value == null ? null : Math.max(minimum, Math.min(maximum, value));
    }

    /**
     * Clamps a nullable normalized audio-feature threshold into <code>[0.0, 1.0]</code>.
     *
     * @param value
     *            - input threshold, or <code>null</code>.
     * @return clamped value in <code>[0.0, 1.0]</code>, or <code>null</code> if input was <code>null</code>.
     */
    private static Double clampUnit(Double value) {
        return value == null ? null : Math.max(0.0, Math.min(1.0, value));
    }

    /**
     * Appends an optional <code>AND column operator ?</code> SQL predicate when <code>value</code> is non-null.
     *
     * @param sql
     *            - SQL query builder.
     * @param parameters
     *            - ordered bind parameter list.
     * @param condition
     *            - SQL predicate containing a single <code>?</code> placeholder.
     * @param value
     *            - bind value, or <code>null</code> to skip.
     */
    private static void appendCondition(StringBuilder sql, List<Object> parameters, String condition, Object value) {
        if (value != null) {
            sql.append(" AND ").append(condition);
            parameters.add(value);
        }
    }

    /**
     * Executes a parameterized SQLite query against <code>tracks</code> ordered by <code>popularity DESC, id ASC</code>.
     *
     * @param filter
     *            - validated {@link TrackFilter} constraints.
     * @param fetchLimit
     *            - maximum number of candidate rows to retrieve for downstream policy evaluation.
     * @return list of matching {@link Track} rows from SQLite.
     * @throws IllegalStateException
     *             if the SQLite query execution fails.
     */
    private List<Track> queryCandidates(TrackFilter filter, int fetchLimit) {
        StringBuilder sql = new StringBuilder(
                "SELECT id, title, artist, genre, duration_sec, bpm, energy, valence, danceability, popularity, explicit " +
                "FROM tracks WHERE 1=1"
        );
        List<Object> parameters = new ArrayList<>();
        if (filter.getTitle() != null) {
            appendCondition(sql, parameters, "LOWER(title) LIKE ?",
                    "%" + filter.getTitle().toLowerCase(Locale.ROOT) + "%");
        }
        if (filter.getArtist() != null) {
            appendCondition(sql, parameters, "LOWER(artist) LIKE ?",
                    "%" + filter.getArtist().toLowerCase(Locale.ROOT) + "%");
        }
        if (filter.getGenre() != null) {
            appendCondition(sql, parameters, "LOWER(genre) LIKE ?",
                    "%" + filter.getGenre() + "%");
        }
        appendCondition(sql, parameters, "duration_sec >= ?", filter.getMinDurationSeconds());
        appendCondition(sql, parameters, "duration_sec <= ?", filter.getMaxDurationSeconds());
        appendCondition(sql, parameters, "bpm >= ?", filter.getMinBpm());
        appendCondition(sql, parameters, "bpm <= ?", filter.getMaxBpm());
        appendCondition(sql, parameters, "energy >= ?", filter.getMinEnergy());
        appendCondition(sql, parameters, "energy <= ?", filter.getMaxEnergy());
        appendCondition(sql, parameters, "valence >= ?", filter.getMinValence());
        appendCondition(sql, parameters, "valence <= ?", filter.getMaxValence());
        appendCondition(sql, parameters, "danceability >= ?", filter.getMinDanceability());
        appendCondition(sql, parameters, "danceability <= ?", filter.getMaxDanceability());
        appendCondition(sql, parameters, "popularity >= ?", filter.getMinPopularity());
        appendCondition(sql, parameters, "popularity <= ?", filter.getMaxPopularity());
        sql.append(" ORDER BY popularity DESC, id ASC LIMIT ?");
        parameters.add(fetchLimit);

        List<Track> tracks = new ArrayList<>();
        try (Connection connection = DriverManager.getConnection(jdbcUrl);
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < parameters.size(); i++) {
                Object parameterValue = parameters.get(i);
                if (parameterValue instanceof Integer integerValue) statement.setInt(i + 1, integerValue);
                else if (parameterValue instanceof Double doubleValue) statement.setDouble(i + 1, doubleValue);
                else statement.setString(i + 1, String.valueOf(parameterValue));
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    tracks.add(new Track(
                            resultSet.getString("id"),
                            resultSet.getString("title"),
                            resultSet.getString("artist"),
                            resultSet.getString("genre"),
                            resultSet.getInt("duration_sec"),
                            resultSet.getInt("bpm"),
                            resultSet.getDouble("energy"),
                            resultSet.getDouble("valence"),
                            resultSet.getDouble("danceability"),
                            resultSet.getInt("popularity"),
                            resultSet.getInt("explicit") != 0
                    ));
                }
            }
        } catch (Exception exception) {
            throw new IllegalStateException("SQLite query failed", exception);
        }
        return tracks;
    }
}
