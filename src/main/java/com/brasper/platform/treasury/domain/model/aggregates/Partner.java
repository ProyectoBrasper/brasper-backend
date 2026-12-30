package com.brasper.platform.treasury.domain.model.aggregates;

import com.brasper.platform.treasury.domain.model.commands.RegisterPartnerCommand;
import com.brasper.platform.treasury.domain.model.commands.RegisterPartnerContributionCommand;
import com.brasper.platform.treasury.domain.model.commands.UpdatePartnerCommand;
import com.brasper.platform.treasury.domain.model.entities.PartnerContribution;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "partners", uniqueConstraints = @UniqueConstraint(
        name = Partner.FULL_NAME_UNIQUE_CONSTRAINT, columnNames = "full_name"))
public class Partner {

    public static final String FULL_NAME_UNIQUE_CONSTRAINT = "uk_partners_full_name";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false, length = 200)
    private String fullName;

    @Column(length = 100)
    private String role;

    @Column(nullable = false)
    private boolean active = true;

    // shortcut: eager contributions for small histories, use paged queries when histories grow.
    @OneToMany(mappedBy = "partner", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    private List<PartnerContribution> contributions = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Partner() {
    }

    public Partner(RegisterPartnerCommand command) {
        this.fullName = requireFullName(command.fullName());
        this.role = normalizeRole(command.role());
    }

    /** Corrects the name or the role; contributions keep pointing to the same partner. */
    public void update(UpdatePartnerCommand command) {
        String newFullName = requireFullName(command.fullName());
        String newRole = normalizeRole(command.role());
        this.fullName = newFullName;
        this.role = newRole;
    }

    private static String requireFullName(String fullName) {
        if (fullName == null || fullName.isBlank() || fullName.strip().length() > 200) {
            throw new IllegalArgumentException("Full name is required and must not exceed 200 characters");
        }
        return fullName.strip();
    }

    private static String normalizeRole(String role) {
        String value = role == null || role.isBlank() ? null : role.strip();
        if (value != null && value.length() > 100) {
            throw new IllegalArgumentException("Role must not exceed 100 characters");
        }
        return value;
    }

    public PartnerContribution registerContribution(RegisterPartnerContributionCommand command) {
        if (!active) {
            throw new IllegalStateException("Partner " + id + " is inactive");
        }
        PartnerContribution contribution = new PartnerContribution(this, command);
        contributions.add(contribution);
        updatedAt = Instant.now();
        return contribution;
    }

    /** Stops taking contributions; the ones it made stay. */
    public void deactivate() {
        if (!active) {
            throw new IllegalStateException("Already inactive");
        }
        active = false;
    }

    public void reactivate() {
        if (active) {
            throw new IllegalStateException("Already active");
        }
        active = true;
    }

    public boolean isActive() {
        return active;
    }

    @PrePersist
    void onCreate() {
        createdAt = updatedAt = Instant.now();
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getRole() {
        return role;
    }

    public List<PartnerContribution> getContributions() {
        return List.copyOf(contributions);
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
