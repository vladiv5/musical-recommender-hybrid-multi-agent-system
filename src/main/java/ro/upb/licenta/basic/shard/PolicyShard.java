package ro.upb.licenta.basic.shard;

import net.xqhs.flash.core.agent.AgentEvent;
import net.xqhs.flash.core.agent.AgentWave;
import net.xqhs.flash.core.shard.AgentShardDesignation;
import net.xqhs.flash.core.shard.AgentShardGeneral;
import ro.upb.licenta.basic.model.DecisionItem;
import ro.upb.licenta.basic.model.PolicyRequest;
import ro.upb.licenta.basic.model.QueryResult;
import ro.upb.licenta.basic.model.Track;
import ro.upb.licenta.basic.model.TrackFilter;
import ro.upb.licenta.basic.util.Utils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Classical deterministic policy arbiter shard (<code>Agent 3</code>, zero LLM calls) that evaluates candidates
 * supplied by <code>CatalogAgent</code> against strict rules (explicit filter, excluded artist, maximum one track per
 * artist) and returns the final {@link QueryResult} to <code>CoordinatorAgent</code>.
 */
public class PolicyShard extends AgentShardGeneral {
    /**
     * Creates a {@link PolicyShard} registered under the custom shard designation <code>"policy"</code>.
     */
    public PolicyShard() {
        super(AgentShardDesignation.customShard("policy"));
    }

    /**
     * Handles incoming {@link AgentEvent.AgentEventType#AGENT_WAVE} proposals from <code>CatalogAgent</code>, inspects
     * candidates in order until <code>filter.getLimit()</code> tracks are accepted, logs each <code>ACCEPT</code> or
     * <code>REJECT</code> verdict with its rule reason, and sends the {@link QueryResult} back to
     * <code>policyRequest.getReplyTo()</code>.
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
        PolicyRequest policyRequest = Utils.fromJson(wave.getContent(), PolicyRequest.class);
        TrackFilter filter = policyRequest.getValidatedFilter();

        boolean allowExplicit = Boolean.TRUE.equals(filter.getAllowExplicit());
        String excludedArtistLowercase = filter.getExcludeArtist() == null
                ? null
                : filter.getExcludeArtist().toLowerCase(Locale.ROOT);
        Set<String> usedArtists = new HashSet<>();
        List<Track> selected = new ArrayList<>();
        List<DecisionItem> decisions = new ArrayList<>();
        int rejectedCount = 0;

        System.out.println("\n[STEP 5] PolicyAgent evaluating candidates (rules: allowExplicit="
                + allowExplicit + ", no excluded artist, max 1 track/artist):");
        for (Track track : policyRequest.getCandidates()) {
            if (selected.size() >= filter.getLimit()) {
                break;
            }
            String artistLowercase = track.getArtist().toLowerCase(Locale.ROOT);
            String verdict;
            String reason;

            if (!allowExplicit && track.isExplicit()) {
                verdict = "REJECT";
                reason = "explicit content not allowed";
                rejectedCount++;
            } else if (excludedArtistLowercase != null && artistLowercase.contains(excludedArtistLowercase)) {
                verdict = "REJECT";
                reason = "artist excluded by user ('" + filter.getExcludeArtist() + "')";
                rejectedCount++;
            } else if (!usedArtists.add(artistLowercase)) {
                verdict = "REJECT";
                reason = "artist already selected (max 1 track/artist)";
                rejectedCount++;
            } else {
                verdict = "ACCEPT";
                reason = "passes all rules (pop=" + track.getPopularity()
                        + ", E=" + track.getEnergy() + ", " + track.getBpm() + " BPM)";
                selected.add(track);
            }

            decisions.add(new DecisionItem(track.getTitle(), track.getArtist(), verdict, reason));
            System.out.printf("  [%s] %s - %s -> %s%n", verdict, track.getTitle(), track.getArtist(), reason);
        }

        String summary = String.format(
                Locale.US,
                "PolicyAgent final decision: %d accepted, %d rejected out of %d evaluated.",
                selected.size(), rejectedCount, decisions.size()
        );
        QueryResult result = new QueryResult(
                filter, selected, decisions, policyRequest.getCandidates().size(), summary
        );
        System.out.println();
        sendMessageFromShard(new AgentWave(Utils.toJson(result), policyRequest.getReplyTo(), "coordinator"));
    }
}
