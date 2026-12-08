package com.leadscout.lead;

import com.leadscout.ai.GeminiClient;
import com.leadscout.lead.LeadDtos.*;
import com.leadscout.places.PlacesClient;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class LeadController {

    private final LeadService service;
    private final PlacesClient places;
    private final GeminiClient gemini;

    public LeadController(LeadService service, PlacesClient places, GeminiClient gemini) {
        this.service = service;
        this.places = places;
        this.gemini = gemini;
    }

    @GetMapping("/health")
    public Health health() {
        return new Health(places.mode(), gemini.isEnabled(), gemini.isEnabled() ? gemini.model() : null);
    }

    @PostMapping("/searches")
    public List<Lead> search(@Valid @RequestBody SearchRequest req) {
        return service.search(req);
    }

    @GetMapping("/leads")
    public List<Lead> list(@RequestParam(required = false) LeadStatus status) {
        return service.list(status);
    }

    @PatchMapping("/leads/{id}/status")
    public Lead updateStatus(@PathVariable Long id, @Valid @RequestBody StatusUpdate body) {
        return service.updateStatus(id, body.status());
    }

    @PostMapping("/leads/{id}/outreach")
    public Lead outreach(@PathVariable Long id, @Valid @RequestBody(required = false) OutreachRequest body) {
        return service.generateOutreach(id, body == null ? null : body.senderName());
    }

    @PatchMapping("/leads/{id}/outreach")
    public Lead saveMessage(@PathVariable Long id, @Valid @RequestBody MessageUpdate body) {
        return service.updateMessage(id, body.message());
    }

    @DeleteMapping("/leads/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping(value = "/leads/export.csv")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) LeadStatus status) {
        byte[] bytes = service.toCsv(service.list(status)).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"leads-" + LocalDate.now() + ".csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(bytes);
    }
}
