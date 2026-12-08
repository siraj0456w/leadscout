package com.leadscout.lead;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class LeadDtos {

    private LeadDtos() {}

    public record SearchRequest(
            @NotBlank @Size(max = 80) String businessType,
            @NotBlank @Size(max = 80) String city,
            @Size(max = 120) String offering
    ) {}

    public record StatusUpdate(@NotNull LeadStatus status) {}

    public record OutreachRequest(@Size(max = 60) String senderName) {}

    public record MessageUpdate(@Size(max = 4000) String message) {}

    public record Health(String placesMode, boolean aiEnabled, String aiModel) {}
}
