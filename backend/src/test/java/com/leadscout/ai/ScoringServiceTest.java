package com.leadscout.ai;

import com.leadscout.lead.Lead;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ScoringServiceTest {

    private final ScoringService scoring = new ScoringService(new GeminiClient("", "test"));

    private Lead lead(String website, double rating, int reviews) {
        Lead l = new Lead();
        l.setId(1L);
        l.setName("Test Clinic");
        l.setWebsite(website);
        l.setRating(rating);
        l.setReviewCount(reviews);
        l.setOffering("website design");
        return l;
    }

    @Test
    void popularBusinessWithoutWebsiteIsHotLead() {
        ScoringService.Score s = scoring.ruleScore(lead(null, 4.6, 350));
        assertThat(s.score()).isGreaterThanOrEqualTo(85);
        assertThat(s.reason()).startsWith("No website");
    }

    @Test
    void tinyBusinessWithWebsiteIsColdLead() {
        ScoringService.Score s = scoring.ruleScore(lead("https://clinic.in", 4.0, 3));
        assertThat(s.score()).isLessThan(50);
    }

    @Test
    void socialOnlyPageCountsAsBasicWebsite() {
        assertThat(ScoringService.websiteKind("https://www.instagram.com/clinic")).isEqualTo("basic");
        assertThat(ScoringService.websiteKind("https://clinic.in")).isEqualTo("full");
        assertThat(ScoringService.websiteKind(null)).isEqualTo("none");
    }

    @Test
    void scoresAlwaysStayWithinRange() {
        Lead l = lead(null, 5.0, 5000);
        scoring.scoreAll(List.of(l));
        assertThat(l.getScore()).isBetween(0, 100);
        assertThat(l.getScoreReason()).isNotBlank();
    }

    @Test
    void stripsMarkdownFencesFromAiJson() {
        assertThat(ScoringService.stripFences("```json\n[1]\n```")).isEqualTo("[1]");
    }
}
