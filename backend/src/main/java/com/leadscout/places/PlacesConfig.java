package com.leadscout.places;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Uses Google Places when an API key is configured, otherwise falls back to demo data. */
@Configuration
public class PlacesConfig {

    private static final Logger log = LoggerFactory.getLogger(PlacesConfig.class);

    @Bean
    public PlacesClient placesClient(@Value("${app.places.api-key}") String apiKey,
                                     @Value("${app.places.daily-limit}") int dailyLimit) {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("GOOGLE_PLACES_API_KEY not set: running in DEMO mode with sample businesses.");
            return new DemoPlacesClient();
        }
        log.info("Google Places enabled (daily limit: {} calls).", dailyLimit);
        return new GooglePlacesClient(apiKey, dailyLimit);
    }
}
