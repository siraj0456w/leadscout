package com.leadscout.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.leadscout.lead.Lead;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Scores leads 0-100 with a short explanation.
 *
 * 1. A transparent rule-based score is always computed (works offline, easy to explain).
 * 2. If Gemini is configured, all leads from a search are sent in ONE batched call
 *    (stays inside free-tier rate limits) and the AI refines the score and writes the reason.
 */
@Service
public class ScoringService {

    private static final List<String> BASIC_SITE_HOSTS = List.of(
            "instagram", "facebook", "fb.com", "linktr.ee", "business.site", "wa.me",
            "blogspot", "wixsite", "justdial", "sulekha", "google.com/maps");

    private final GeminiClient gemini;
    private final ObjectMapper mapper = new ObjectMapper();

    public ScoringService(GeminiClient gemini) {
        this.gemini = gemini;
    }

    public record Score(int score, String reason) {}

    /** Scores the given leads in place. */
    public void scoreAll(List<Lead> leads) {
        if (leads.isEmpty()) return;
        Map<Long, Score> rules = new HashMap<>();
        for (Lead l : leads) {
            Score s = ruleScore(l);
            rules.put(l.getId(), s);
            l.setScore(s.score());
            l.setScoreReason(s.reason());
        }
        if (gemini.isEnabled()) {
            applyAiScores(leads, rules);
        }
    }

    // ---------------------------------------------------------------- rules

    public Score ruleScore(Lead l) {
        int score = 35;
        List<String> why = new ArrayList<>();

        double rating = l.getRating() == null ? 0 : l.getRating();
        int reviews = l.getReviewCount() == null ? 0 : l.getReviewCount();

        // Demand: an established, busy business can afford to pay and benefits most
        if (reviews >= 300) { score += 22; why.add(reviews + " reviews shows strong footfall"); }
        else if (reviews >= 100) { score += 16; why.add(reviews + " reviews, an established business"); }
        else if (reviews >= 30) { score += 8; why.add("steady customer base (" + reviews + " reviews)"); }
        else if (reviews < 10) { score -= 8; why.add("very few reviews, may be too small"); }

        if (rating >= 4.4) { score += 10; why.add("excellent " + rating + "★ rating"); }
        else if (rating >= 4.0) { score += 5; why.add("good " + rating + "★ rating"); }
        else if (rating > 0 && rating < 3.6) { score += 4; why.add("low " + rating + "★ rating, may need reputation help"); }

        // Gap: weak online presence = opportunity
        switch (websiteKind(l.getWebsite())) {
            case "none" -> { score += 28; why.add(0, "no website"); }
            case "basic" -> { score += 16; why.add(0, "only a social/basic page, no real website"); }
            default -> why.add("already has a website");
        }

        score = Math.max(0, Math.min(100, score));
        String reason = capitalize(String.join(", ", why.subList(0, Math.min(3, why.size())))) + ".";
        return new Score(score, reason);
    }

    public static String websiteKind(String website) {
        if (website == null || website.isBlank()) return "none";
        String w = website.toLowerCase(Locale.ROOT);
        return BASIC_SITE_HOSTS.stream().anyMatch(w::contains) ? "basic" : "full";
    }

    // ---------------------------------------------------------------- AI

    private void applyAiScores(List<Lead> leads, Map<Long, Score> rules) {
        ArrayNode arr = mapper.createArrayNode();
        for (Lead l : leads) {
            ObjectNode n = arr.addObject();
            n.put("id", l.getId());
            n.put("name", l.getName());
            n.put("rating", l.getRating());
            n.put("reviews", l.getReviewCount());
            n.put("website", websiteKind(l.getWebsite()));
            n.put("ruleScore", rules.get(l.getId()).score());
        }
        String offering = leads.get(0).getOffering();

        String prompt = """
                You are a B2B sales analyst. A freelancer/agency sells: "%s".
                Score each local business below from 0-100 on how likely it is to BUY that offering
                and be worth contacting. Consider demand (reviews), quality (rating), and gaps in
                online presence (website: none / basic = social page only / full).
                "ruleScore" is a baseline from simple rules; adjust it with your judgement (usually within ±15).

                Return ONLY a JSON array: [{"id": <id>, "score": <int>, "reason": "<max 20 words, specific, no fluff>"}]

                Businesses:
                %s
                """.formatted(offering, arr.toString());

        gemini.generate(prompt, true).ifPresent(json -> {
            try {
                JsonNode result = mapper.readTree(stripFences(json));
                Map<Long, Lead> byId = new HashMap<>();
                leads.forEach(l -> byId.put(l.getId(), l));
                for (JsonNode r : result) {
                    Lead l = byId.get(r.path("id").asLong());
                    if (l == null || !r.has("score")) continue;
                    l.setScore(Math.max(0, Math.min(100, r.get("score").asInt())));
                    String reason = r.path("reason").asText("");
                    if (!reason.isBlank()) l.setScoreReason(truncate(reason, 900));
                }
            } catch (Exception ignored) {
                // keep rule-based scores
            }
        });
    }

    static String stripFences(String s) {
        String t = s.trim();
        if (t.startsWith("```")) {
            t = t.replaceFirst("^```(json)?", "").replaceFirst("```$", "").trim();
        }
        return t;
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static String capitalize(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
