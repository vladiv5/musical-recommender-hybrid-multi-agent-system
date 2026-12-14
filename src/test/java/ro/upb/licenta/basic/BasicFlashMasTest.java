package ro.upb.licenta.basic;

import net.xqhs.flash.core.composite.CompositeAgent;
import net.xqhs.flash.core.node.Node;
import net.xqhs.flash.local.LocalPylon;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ro.upb.licenta.basic.llm.LlmClient;
import ro.upb.licenta.basic.model.LlmParseResponse;
import ro.upb.licenta.basic.model.QueryResult;
import ro.upb.licenta.basic.model.TrackFilter;
import ro.upb.licenta.basic.shard.CatalogShard;
import ro.upb.licenta.basic.shard.CoordinatorShard;
import ro.upb.licenta.basic.shard.PolicyShard;
import ro.upb.licenta.basic.util.Utils;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test verifying the three FLASH-MAS agents
 * ({@link CoordinatorShard}, {@link CatalogShard}, and
 * {@link PolicyShard}) over a temporary SQLite catalog and a deterministic stub
 * {@link LlmClient}.
 */
class BasicFlashMasTest {

        /**
         * Boots a full local FLASH-MAS {@link Node} with all three agents and asserts
         * that policy filtering enforces
         * non-explicit tracks, user artist exclusions, and the max-one-track-per-artist
         * constraint.
         *
         * @param tempDirectory
         *                      - JUnit temporary directory holding the isolated test
         *                      SQLite
         *                      database.
         * @throws Exception
         *                   if database setup or FLASH-MAS node lifecycle operations
         *                   fail.
         */
        @Test
        void threeFlashMasAgentsTraceAndEnforcePolicies(@TempDir Path tempDirectory) throws Exception {
                Path databasePath = tempDirectory.resolve("spotify.db");
                try (Connection connection = DriverManager
                                .getConnection("jdbc:sqlite:" + databasePath.toAbsolutePath());
                                Statement statement = connection.createStatement()) {
                        statement.execute("""
                                        CREATE TABLE tracks (
                                            id TEXT PRIMARY KEY, title TEXT, artist TEXT, genre TEXT,
                                            duration_sec INTEGER, bpm INTEGER, energy REAL, valence REAL,
                                            danceability REAL, popularity INTEGER, explicit INTEGER
                                        )
                                        """);
                        try (PreparedStatement insertStatement = connection.prepareStatement(
                                        "INSERT INTO tracks VALUES (?,?,?,?,?,?,?,?,?,?,?)")) {
                                insert(insertStatement, "t_exp", "Explicit Track", "Band X", "rock", 205, 130, 0.90,
                                                0.65, 0.58, 99, 1);
                                insert(insertStatement, "t_exc", "Believer", "Imagine Dragons", "rock", 204, 125, 0.78,
                                                0.67, 0.78, 95, 0);
                                insert(insertStatement, "t_ok1", "Song 1", "Band A", "rock", 210, 128, 0.85, 0.60, 0.55,
                                                88, 0);
                                insert(insertStatement, "t_dup", "Song 1b", "Band A", "rock", 190, 126, 0.82, 0.55,
                                                0.52, 87, 0);
                                insert(insertStatement, "t_ok2", "Song 2", "Band B", "alt-rock", 200, 134, 0.78, 0.50,
                                                0.50, 86, 0);
                                insert(insertStatement, "t_ok3", "Song 3", "Band C", "rock", 195, 122, 0.88, 0.70, 0.60,
                                                82, 0);
                        }
                }

                Node node = new Node();
                node.configure(Utils.createParameterMap("testNode", "keep", "-1"));
                LocalPylon pylon = new LocalPylon();
                pylon.configure(Utils.createParameterMap("testPylon"));
                pylon.addContext(node.asContext());
                node.registerEntity("pylon", pylon, pylon.getName());

                TrackFilter stubFilter = new TrackFilter();
                stubFilter.setGenre("rock");
                stubFilter.setMinEnergy(0.70);
                stubFilter.setMinBpm(120);
                stubFilter.setExcludeArtist("Imagine Dragons");
                stubFilter.setLimit(3);
                LlmClient stubLlm = prompt -> new LlmParseResponse(
                                stubFilter,
                                "stub-qwen2.5:7b", "stub", 12, "system prompt", "{\"genre\":\"rock\"}");
                CoordinatorShard coordinatorShard = new CoordinatorShard(stubLlm);
                CompositeAgent coordinatorAgent = Utils.createAndRegisterAgent(
                                node, pylon, "CoordinatorAgent", coordinatorShard);
                CompositeAgent catalogAgent = Utils.createAndRegisterAgent(
                                node, pylon, "CatalogAgent", new CatalogShard(databasePath));
                CompositeAgent policyAgent = Utils.createAndRegisterAgent(
                                node, pylon, "PolicyAgent", new PolicyShard());

                node.start();
                while (!coordinatorAgent.isRunning() || !catalogAgent.isRunning() || !policyAgent.isRunning()) {
                        Thread.sleep(20);
                }
                try {
                        QueryResult queryResult = coordinatorShard.query(
                                        "Find 3 energetic fast rock tracks without Imagine Dragons", false);
                        assertEquals(3, queryResult.getSelectedTracks().size());
                        assertTrue(queryResult.getSelectedTracks().stream()
                                        .noneMatch(track -> track.isExplicit()
                                                        || track.getArtist().contains("Imagine Dragons")));
                        assertTrue(queryResult.getDecisions().stream()
                                        .anyMatch(decision -> "REJECT".equals(decision.getVerdict())
                                                        && decision.getReason().contains("explicit")));
                        assertTrue(queryResult.getDecisions().stream()
                                        .anyMatch(decision -> "REJECT".equals(decision.getVerdict())
                                                        && decision.getReason().contains("excluded")));
                        assertTrue(queryResult.getDecisions().stream()
                                        .anyMatch(decision -> "REJECT".equals(decision.getVerdict())
                                                        && decision.getReason().contains("max 1")));
                        assertEquals(3, queryResult.getDecisions().stream()
                                        .filter(decision -> "ACCEPT".equals(decision.getVerdict())).count());
                } finally {
                        node.stop();
                }
        }

        /**
         * Verifies {@link CatalogShard#validateFilter(TrackFilter)} bound clamping and interval normalization, plus
         * end-to-end execution of extended SQL and policy attributes (<code>artist</code>, <code>maxEnergy</code>,
         * <code>maxBpm</code>, <code>minDurationSeconds</code>, <code>maxDurationSeconds</code>,
         * <code>maxPopularity</code>, and <code>allowExplicit</code>).
         *
         * @param tempDirectory
         *               - JUnit temporary directory holding the isolated test SQLite database.
         * @throws Exception
         *                   if database setup or FLASH-MAS node lifecycle operations fail.
         */
        @Test
        void validateFilterAndExtendedTrackFilterAttributes(@TempDir Path tempDirectory) throws Exception {
                TrackFilter raw = new TrackFilter();
                raw.setGenre("  Indie ");
                raw.setMinEnergy(1.4);
                raw.setMaxEnergy(0.3);
                raw.setMinBpm(260);
                raw.setMaxBpm(95);
                raw.setMinPopularity(90);
                raw.setMaxPopularity(20);
                raw.setLimit(50);

                TrackFilter validated = CatalogShard.validateFilter(raw);
                assertEquals("indie", validated.getGenre());
                assertEquals(0.3, validated.getMinEnergy());
                assertEquals(1.0, validated.getMaxEnergy());
                assertEquals(95, validated.getMinBpm());
                assertEquals(220, validated.getMaxBpm());
                assertEquals(20, validated.getMinPopularity());
                assertEquals(90, validated.getMaxPopularity());
                assertEquals(10, validated.getLimit());

                Path databasePath = tempDirectory.resolve("spotify_extended.db");
                try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + databasePath.toAbsolutePath());
                                Statement statement = connection.createStatement()) {
                        statement.execute("""
                                        CREATE TABLE tracks (
                                            id TEXT PRIMARY KEY, title TEXT, artist TEXT, genre TEXT,
                                            duration_sec INTEGER, bpm INTEGER, energy REAL, valence REAL,
                                            danceability REAL, popularity INTEGER, explicit INTEGER
                                        )
                                        """);
                        try (PreparedStatement insertStatement = connection.prepareStatement(
                                        "INSERT INTO tracks VALUES (?,?,?,?,?,?,?,?,?,?,?)")) {
                                insert(insertStatement, "t1", "Calm Explicit", "Coldplay", "pop", 210, 88, 0.35, 0.40,
                                                0.45, 45, 1);
                                insert(insertStatement, "t2", "Too Energetic", "Coldplay", "pop", 210, 88, 0.90, 0.70,
                                                0.75, 45, 0);
                                insert(insertStatement, "t3", "Too Popular", "Coldplay", "pop", 210, 88, 0.35, 0.40,
                                                0.45, 95, 0);
                        }
                }

                Node node = new Node();
                node.configure(Utils.createParameterMap("extendedNode", "keep", "-1"));
                LocalPylon pylon = new LocalPylon();
                pylon.configure(Utils.createParameterMap("extendedPylon"));
                pylon.addContext(node.asContext());
                node.registerEntity("pylon", pylon, pylon.getName());

                TrackFilter extendedFilter = new TrackFilter();
                extendedFilter.setArtist("Coldplay");
                extendedFilter.setMaxEnergy(0.50);
                extendedFilter.setMaxBpm(100);
                extendedFilter.setMinDurationSeconds(180);
                extendedFilter.setMaxDurationSeconds(240);
                extendedFilter.setMaxPopularity(60);
                extendedFilter.setAllowExplicit(true);
                extendedFilter.setLimit(2);

                LlmClient stubLlm = prompt -> new LlmParseResponse(
                                extendedFilter, "stub-qwen2.5:7b", "stub", 5, "system prompt", "{}");
                CoordinatorShard coordinatorShard = new CoordinatorShard(stubLlm);
                CompositeAgent coordinatorAgent = Utils.createAndRegisterAgent(
                                node, pylon, "CoordinatorAgent", coordinatorShard);
                CompositeAgent catalogAgent = Utils.createAndRegisterAgent(
                                node, pylon, "CatalogAgent", new CatalogShard(databasePath));
                CompositeAgent policyAgent = Utils.createAndRegisterAgent(
                                node, pylon, "PolicyAgent", new PolicyShard());

                node.start();
                while (!coordinatorAgent.isRunning() || !catalogAgent.isRunning() || !policyAgent.isRunning()) {
                        Thread.sleep(20);
                }
                try {
                        QueryResult queryResult = coordinatorShard.query("Find calm underground tracks by Coldplay",
                                        false);
                        assertEquals(1, queryResult.getSelectedTracks().size());
                        assertEquals("Calm Explicit", queryResult.getSelectedTracks().get(0).getTitle());
                } finally {
                        node.stop();
                }
        }

        /**
         * Inserts one synthetic fixture row into the temporary test <code>tracks</code>
         * table.
         *
         * @param insertStatement
         *                        - prepared SQLite insert statement.
         * @param id
         *                        - track identifier.
         * @param title
         *                        - track title.
         * @param artist
         *                        - track artist.
         * @param genre
         *                        - track genre.
         * @param durationSeconds
         *                        - duration in seconds.
         * @param bpm
         *                        - tempo in BPM.
         * @param energy
         *                        - energy score in <code>[0.0, 1.0]</code>.
         * @param valence
         *                        - valence score in <code>[0.0, 1.0]</code>.
         * @param danceability
         *                        - danceability score in <code>[0.0, 1.0]</code>.
         * @param popularity
         *                        - popularity score in <code>[0, 100]</code>.
         * @param explicitFlag
         *                        - explicit flag (<code>1</code> for explicit,
         *                        <code>0</code>
         *                        otherwise).
         * @throws Exception
         *                   if binding parameters or executing the insert fails.
         */
        private static void insert(
                        PreparedStatement insertStatement, String id, String title, String artist, String genre,
                        int durationSeconds, int bpm, double energy, double valence, double danceability,
                        int popularity, int explicitFlag) throws Exception {
                insertStatement.setString(1, id);
                insertStatement.setString(2, title);
                insertStatement.setString(3, artist);
                insertStatement.setString(4, genre);
                insertStatement.setInt(5, durationSeconds);
                insertStatement.setInt(6, bpm);
                insertStatement.setDouble(7, energy);
                insertStatement.setDouble(8, valence);
                insertStatement.setDouble(9, danceability);
                insertStatement.setInt(10, popularity);
                insertStatement.setInt(11, explicitFlag);
                insertStatement.executeUpdate();
        }
}
