package com.leadscout.places;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Generates realistic-looking but fictional businesses so the app can be demoed
 * without any API keys. Results are deterministic for the same query.
 * Websites use the reserved example.com domain; no phone numbers are generated.
 */
public class DemoPlacesClient implements PlacesClient {

    private static final String[] PREFIXES = {
            "Sunrise", "Lotus", "Green Leaf", "Silver Oak", "Blue Orchid", "Harmony",
            "Pearl", "Banyan", "Saffron", "Lakeview", "Metro", "Evergreen",
            "Crescent", "Maple", "Riverside", "Golden Hour", "Nova", "Heritage"
    };
    private static final String[] STREETS = {
            "MG Road", "Station Road", "Main Road", "Market Street", "Ring Road",
            "Park Avenue", "Temple Street", "Lake Road", "College Road", "High Street"
    };

    @Override
    public List<PlaceResult> search(String textQuery, int maxResults) {
        String[] parts = textQuery.split(" in ", 2);
        String type = toTitle(singular(parts[0].trim()));
        String city = parts.length > 1 ? toTitle(parts[1].trim()) : "Your City";

        Random rnd = new Random(textQuery.toLowerCase(Locale.ROOT).hashCode());
        int count = Math.min(maxResults, 12 + rnd.nextInt(5));
        List<PlaceResult> out = new ArrayList<>();
        List<String> prefixes = new ArrayList<>(List.of(PREFIXES));
        java.util.Collections.shuffle(prefixes, rnd);

        for (int i = 0; i < count; i++) {
            String name = prefixes.get(i % prefixes.size()) + " " + type;
            String slug = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-");
            String address = (1 + rnd.nextInt(220)) + ", " + STREETS[rnd.nextInt(STREETS.length)] + ", " + city;

            // Mix of: no website, social-only page, and a proper website
            int w = rnd.nextInt(10);
            String website = w < 4 ? null
                    : w < 6 ? "https://instagram.example.com/" + slug
                    : "https://" + slug + ".example.com";

            double rating = Math.round((3.4 + rnd.nextDouble() * 1.5) * 10) / 10.0;
            int reviews = switch (rnd.nextInt(4)) {
                case 0 -> rnd.nextInt(15);
                case 1 -> 15 + rnd.nextInt(80);
                case 2 -> 100 + rnd.nextInt(300);
                default -> 400 + rnd.nextInt(900);
            };

            out.add(new PlaceResult(
                    "demo-" + Integer.toHexString((textQuery + i).toLowerCase(Locale.ROOT).hashCode()),
                    name, address, null, website, null, rating, reviews));
        }
        return out;
    }

    private static String singular(String s) {
        if (s.endsWith("ies")) return s.substring(0, s.length() - 3) + "y";
        if (s.endsWith("s") && !s.endsWith("ss")) return s.substring(0, s.length() - 1);
        return s;
    }

    private static String toTitle(String s) {
        StringBuilder b = new StringBuilder();
        for (String w : s.split("\\s+")) {
            if (w.isEmpty()) continue;
            b.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1).toLowerCase(Locale.ROOT)).append(' ');
        }
        return b.toString().trim();
    }

    @Override
    public String mode() {
        return "demo";
    }
}
