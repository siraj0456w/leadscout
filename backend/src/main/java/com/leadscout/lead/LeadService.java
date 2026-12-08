package com.leadscout.lead;

import com.leadscout.ai.OutreachService;
import com.leadscout.ai.ScoringService;
import com.leadscout.lead.LeadDtos.SearchRequest;
import com.leadscout.places.PlaceResult;
import com.leadscout.places.PlacesClient;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class LeadService {

    public static final String DEFAULT_OFFERING = "website design and digital marketing";

    private final LeadRepository repo;
    private final PlacesClient places;
    private final ScoringService scoring;
    private final OutreachService outreach;
    private final int maxResults;

    public LeadService(LeadRepository repo, PlacesClient places, ScoringService scoring,
                       OutreachService outreach, @Value("${app.places.max-results}") int maxResults) {
        this.repo = repo;
        this.places = places;
        this.scoring = scoring;
        this.outreach = outreach;
        this.maxResults = maxResults;
    }

    /** Finds businesses, saves new ones (skipping duplicates), scores them and returns the results. */
    @Transactional
    public List<Lead> search(SearchRequest req) {
        String type = req.businessType().trim();
        String city = req.city().trim();
        String offering = (req.offering() == null || req.offering().isBlank())
                ? DEFAULT_OFFERING : req.offering().trim();

        List<PlaceResult> found = places.search(type + " in " + city, maxResults);
        if (found.isEmpty()) return List.of();

        Map<String, Lead> existing = repo.findByPlaceIdIn(found.stream().map(PlaceResult::placeId).toList())
                .stream().collect(Collectors.toMap(Lead::getPlaceId, Function.identity()));

        List<Lead> all = new ArrayList<>();
        List<Lead> toScore = new ArrayList<>();
        for (PlaceResult p : found) {
            Lead lead = existing.get(p.placeId());
            boolean isNew = lead == null;
            if (isNew) {
                lead = new Lead();
                lead.setPlaceId(p.placeId());
            }
            // Refresh public business details every time
            lead.setName(p.name());
            lead.setAddress(p.address());
            lead.setPhone(p.phone());
            lead.setWebsite(p.website());
            lead.setMapsUrl(p.mapsUrl());
            lead.setRating(p.rating());
            lead.setReviewCount(p.reviewCount());
            lead.setBusinessType(type);
            lead.setCity(city);
            // Re-score if new, or if the user is now selling something different
            if (isNew || !offering.equalsIgnoreCase(lead.getOffering())) {
                lead.setOffering(offering);
                toScore.add(lead);
            }
            all.add(lead);
        }

        repo.saveAll(all);          // assigns ids, needed for batched AI scoring
        scoring.scoreAll(toScore);
        repo.saveAll(toScore);

        all.sort(Comparator.comparing(Lead::getScore, Comparator.nullsLast(Comparator.reverseOrder())));
        return all;
    }

    public List<Lead> list(LeadStatus status) {
        return status == null ? repo.findAllByOrderByScoreDescIdDesc()
                : repo.findByStatusOrderByScoreDescIdDesc(status);
    }

    public Lead get(Long id) {
        return repo.findById(id).orElseThrow(() -> new EntityNotFoundException("Lead " + id + " not found"));
    }

    @Transactional
    public Lead updateStatus(Long id, LeadStatus status) {
        Lead lead = get(id);
        lead.setStatus(status);
        return repo.save(lead);
    }

    @Transactional
    public Lead generateOutreach(Long id, String senderName) {
        Lead lead = get(id);
        lead.setOutreachMessage(outreach.draft(lead, senderName));
        return repo.save(lead);
    }

    @Transactional
    public Lead updateMessage(Long id, String message) {
        Lead lead = get(id);
        lead.setOutreachMessage(message);
        return repo.save(lead);
    }

    @Transactional
    public void delete(Long id) {
        repo.delete(get(id));
    }

    public String toCsv(List<Lead> leads) {
        StringBuilder sb = new StringBuilder(
                "Name,Score,Status,Rating,Reviews,Website,Phone,Address,Business Type,City,Why,Maps Link,Outreach Message\n");
        for (Lead l : leads) {
            sb.append(String.join(",",
                    csv(l.getName()), csv(l.getScore()), csv(l.getStatus()), csv(l.getRating()),
                    csv(l.getReviewCount()), csv(l.getWebsite()), csv(l.getPhone()), csv(l.getAddress()),
                    csv(l.getBusinessType()), csv(l.getCity()), csv(l.getScoreReason()),
                    csv(l.getMapsUrl()), csv(l.getOutreachMessage()))).append('\n');
        }
        return sb.toString();
    }

    private static String csv(Object value) {
        if (value == null) return "";
        String s = value.toString();
        // Prevent spreadsheet formula injection when opened in Excel / Sheets
        if (!s.isEmpty() && "=+-@".indexOf(s.charAt(0)) >= 0) s = "'" + s;
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
