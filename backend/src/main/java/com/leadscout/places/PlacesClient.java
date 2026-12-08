package com.leadscout.places;

import java.util.List;

public interface PlacesClient {

    List<PlaceResult> search(String textQuery, int maxResults);

    /** "live" when calling Google, "demo" when generating sample data. */
    String mode();
}
