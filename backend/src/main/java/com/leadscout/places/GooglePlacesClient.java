package com.leadscout.places;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Calls the official Google Places API (New) Text Search endpoint.
 * Docs: https://developers.google.com/maps/documentation/places/web-service/text-search
 *
 * A field mask keeps the response (and the billing SKU) limited to what we use.
 * An in-memory daily counter caps calls so a bug or a leaked key can't run up a bill.
 */
public class GooglePlacesClient implements PlacesClient {

    private static final String FIELD_MASK = String.join(",",
            "places.id",
            "places.displayName",
            "places.formattedAddress",
            "places.nationalPhoneNumber",
            "places.websiteUri",
            "places.googleMapsUri",
            "places.rating",
            "places.userRatingCount",
            "places.businessStatus");

    private final RestClient http;
    private final String apiKey;
    private final int dailyLimit;

    private LocalDate counterDate = LocalDate.now();
    private int callsToday = 0;

    public GooglePlacesClient(String apiKey, int dailyLimit) {
        this.apiKey = apiKey;
        this.dailyLimit = dailyLimit;
        this.http = RestClient.builder().baseUrl("https://places.googleapis.com").build();
    }

    @Override
    public List<PlaceResult> search(String textQuery, int maxResults) {
        checkDailyLimit();

        JsonNode response = http.post()
                .uri("/v1/places:searchText")
                .header("X-Goog-Api-Key", apiKey)
                .header("X-Goog-FieldMask", FIELD_MASK)
                .body(Map.of("textQuery", textQuery, "pageSize", Math.min(maxResults, 20)))
                .retrieve()
                .body(JsonNode.class);

        List<PlaceResult> results = new ArrayList<>();
        if (response == null || !response.has("places")) return results;

        for (JsonNode p : response.get("places")) {
            // Skip businesses that have shut down
            String status = p.path("businessStatus").asText("");
            if (status.startsWith("CLOSED")) continue;

            results.add(new PlaceResult(
                    p.path("id").asText(),
                    p.path("displayName").path("text").asText("Unknown"),
                    textOrNull(p, "formattedAddress"),
                    textOrNull(p, "nationalPhoneNumber"),
                    textOrNull(p, "websiteUri"),
                    textOrNull(p, "googleMapsUri"),
                    p.has("rating") ? p.get("rating").asDouble() : null,
                    p.has("userRatingCount") ? p.get("userRatingCount").asInt() : 0
            ));
        }
        return results;
    }

    private synchronized void checkDailyLimit() {
        LocalDate today = LocalDate.now();
        if (!today.equals(counterDate)) {
            counterDate = today;
            callsToday = 0;
        }
        if (callsToday >= dailyLimit) {
            throw new IllegalStateException(
                    "Daily search limit reached (" + dailyLimit + "). Try again tomorrow or raise PLACES_DAILY_LIMIT.");
        }
        callsToday++;
    }

    private static String textOrNull(JsonNode node, String field) {
        return node.hasNonNull(field) ? node.get(field).asText() : null;
    }

    @Override
    public String mode() {
        return "live";
    }
}
