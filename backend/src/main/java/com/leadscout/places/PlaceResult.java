package com.leadscout.places;

/** A business found by a places provider. Only public business info, no personal data. */
public record PlaceResult(
        String placeId,
        String name,
        String address,
        String phone,
        String website,
        String mapsUrl,
        Double rating,
        Integer reviewCount
) {}
