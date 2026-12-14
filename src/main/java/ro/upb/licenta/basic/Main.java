package ro.upb.licenta.basic;

import net.xqhs.flash.core.composite.CompositeAgent;
import net.xqhs.flash.core.node.Node;
import net.xqhs.flash.local.LocalPylon;
import ro.upb.licenta.basic.llm.LlmClient;
import ro.upb.licenta.basic.model.QueryResult;
import ro.upb.licenta.basic.model.Track;
import ro.upb.licenta.basic.shard.CatalogShard;
import ro.upb.licenta.basic.shard.CoordinatorShard;
import ro.upb.licenta.basic.shard.PolicyShard;
import ro.upb.licenta.basic.util.Utils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Entry point booting a minimal local FLASH-MAS deployment ({@link Node},
 * {@link LocalPylon}, and three
 * {@link CompositeAgent} instances) and executing a single natural-language
 * music query end to end.
 * <p>
 * The three agents collaborate through
 * {@link net.xqhs.flash.core.agent.AgentWave} messages carrying JSON models
 * from <code>ro.upb.licenta.basic.model</code>: {@link CoordinatorShard}
 * (hybrid LLM parsing and orchestration), {@link CatalogShard}
 * (deterministic SQLite retrieval), and {@link PolicyShard} (deterministic rule
 * enforcement).
 */
public class Main {
    /**
     * Parses CLI arguments, validates required inputs, boots the FLASH-MAS
     * {@link Node} and agents, runs the query
     * through {@link CoordinatorShard#query(String, boolean)}, prints the selected
     * tracks, and shuts down cleanly.
     * <p>
     * Supported flags: <code>--prompt</code> (or <code>MUSIC_PROMPT</code>
     * environment variable), <code>--db</code>
     * (SQLite path, defaults to <code>data/spotify.db</code>),
     * <code>--llm-url</code> (Python LLM sidecar URL,
     * defaults to <code>http://127.0.0.1:8001</code>), and
     * <code>--show-prompt</code>.
     *
     * @param args
     *             - command-line arguments configuring the query prompt, database
     *             path, and LLM sidecar endpoint.
     * @throws Exception
     *                   if FLASH-MAS startup waits are interrupted or node
     *                   lifecycle operations fail.
     */
    public static void main(String[] args) throws Exception {
        String prompt = System.getenv("MUSIC_PROMPT");
        Path databasePath = Path.of("data", "spotify.db");
        String llmUrl = "http://127.0.0.1:8001";
        boolean showPrompt = false;

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--prompt" -> {
                    if (i + 1 < args.length)
                        prompt = args[++i];
                }
                case "--db" -> {
                    if (i + 1 < args.length)
                        databasePath = Path.of(args[++i]);
                }
                case "--llm-url" -> {
                    if (i + 1 < args.length)
                        llmUrl = args[++i];
                }
                case "--show-prompt" -> showPrompt = true;
                default -> {
                }
            }
        }

        if (prompt == null || prompt.isBlank()) {
            System.err.println("Missing prompt. Pass --prompt \"<your query>\"");
            System.exit(1);
        }

        if (!Files.exists(databasePath)) {
            System.err.println("Database not found: " + databasePath.toAbsolutePath());
            System.exit(1);
        }

        Node node = new Node();
        node.configure(Utils.createParameterMap("basicNode", "keep", "-1"));
        LocalPylon pylon = new LocalPylon();
        pylon.configure(Utils.createParameterMap("localPylon"));
        pylon.addContext(node.asContext());
        node.registerEntity("pylon", pylon, pylon.getName());

        CoordinatorShard coordinatorShard = new CoordinatorShard(LlmClient.http(llmUrl));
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
            QueryResult queryResult = coordinatorShard.query(prompt, showPrompt);
            System.out.println("\n================ [FINAL RESULT] ================");
            System.out.println("  " + queryResult.getSummary());
            System.out.println("  Validated filter: " + Utils.toJson(queryResult.getValidatedFilter()));
            for (int i = 0; i < queryResult.getSelectedTracks().size(); i++) {
                Track track = queryResult.getSelectedTracks().get(i);
                System.out.printf(Locale.US,
                        "  %d. %s - %s [genre=%s | %dm%02ds | %d BPM | E=%.2f | V=%.2f | D=%.2f | pop=%d]%n",
                        i + 1, track.getTitle(), track.getArtist(), track.getGenre(),
                        track.getDurationSeconds() / 60, track.getDurationSeconds() % 60,
                        track.getBpm(), track.getEnergy(), track.getValence(),
                        track.getDanceability(), track.getPopularity());
            }
            System.out.println("================================================\n");
        } finally {
            node.stop();
        }
    }
}
