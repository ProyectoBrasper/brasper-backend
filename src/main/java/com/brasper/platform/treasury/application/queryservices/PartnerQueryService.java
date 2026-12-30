package com.brasper.platform.treasury.application.queryservices;

import com.brasper.platform.treasury.domain.model.aggregates.Partner;
import com.brasper.platform.treasury.domain.repositories.PartnerRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PartnerQueryService {

    private final PartnerRepository partners;

    public PartnerQueryService(PartnerRepository partners) {
        this.partners = partners;
    }

    public List<Partner> findAll() {
        return partners.findAll();
    }

    /** All, or only the active ({@code true}) or inactive ({@code false}) ones. Short list: filtered in memory. */
    public List<Partner> findAll(Boolean active) {
        return active == null ? findAll() : findAll().stream().filter(partner -> partner.isActive() == active).toList();
    }

    public Optional<Partner> findById(Long id) {
        return partners.findById(id);
    }
}
