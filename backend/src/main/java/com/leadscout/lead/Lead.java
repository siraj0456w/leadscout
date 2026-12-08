package com.leadscout.lead;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "leads", indexes = {
        @Index(name = "idx_leads_status", columnList = "status"),
        @Index(name = "idx_leads_score", columnList = "score")
})
public class Lead {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Google place id (or demo id). Used to avoid saving the same business twice. */
    @Column(nullable = false, unique = true)
    private String placeId;

    @Column(nullable = false)
    private String name;

    private String address;
    private String phone;
    @Column(length = 1000)
    private String website;
    @Column(length = 1000)
    private String mapsUrl;
    private Double rating;
    private Integer reviewCount;

    private String businessType;
    private String city;
    /** What the user sells, e.g. "website design". Drives scoring and outreach. */
    private String offering;

    private Integer score;
    @Column(length = 1000)
    private String scoreReason;

    @Column(length = 4000)
    private String outreachMessage;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LeadStatus status = LeadStatus.NEW;

    private Instant createdAt;
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = updatedAt = Instant.now();
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    // ----- getters / setters -----
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPlaceId() { return placeId; }
    public void setPlaceId(String placeId) { this.placeId = placeId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getWebsite() { return website; }
    public void setWebsite(String website) { this.website = website; }
    public String getMapsUrl() { return mapsUrl; }
    public void setMapsUrl(String mapsUrl) { this.mapsUrl = mapsUrl; }
    public Double getRating() { return rating; }
    public void setRating(Double rating) { this.rating = rating; }
    public Integer getReviewCount() { return reviewCount; }
    public void setReviewCount(Integer reviewCount) { this.reviewCount = reviewCount; }
    public String getBusinessType() { return businessType; }
    public void setBusinessType(String businessType) { this.businessType = businessType; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getOffering() { return offering; }
    public void setOffering(String offering) { this.offering = offering; }
    public Integer getScore() { return score; }
    public void setScore(Integer score) { this.score = score; }
    public String getScoreReason() { return scoreReason; }
    public void setScoreReason(String scoreReason) { this.scoreReason = scoreReason; }
    public String getOutreachMessage() { return outreachMessage; }
    public void setOutreachMessage(String outreachMessage) { this.outreachMessage = outreachMessage; }
    public LeadStatus getStatus() { return status; }
    public void setStatus(LeadStatus status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
