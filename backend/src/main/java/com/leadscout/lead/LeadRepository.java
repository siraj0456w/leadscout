package com.leadscout.lead;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface LeadRepository extends JpaRepository<Lead, Long> {

    List<Lead> findByPlaceIdIn(Collection<String> placeIds);

    List<Lead> findAllByOrderByScoreDescIdDesc();

    List<Lead> findByStatusOrderByScoreDescIdDesc(LeadStatus status);
}
