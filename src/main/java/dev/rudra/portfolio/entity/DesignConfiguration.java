package dev.rudra.portfolio.entity;

import dev.rudra.portfolio.design.DesignTokens;
import dev.rudra.portfolio.design.ImageTreatment;
import dev.rudra.portfolio.design.LayoutWidth;
import dev.rudra.portfolio.design.MotionPreference;
import dev.rudra.portfolio.design.NavIndicator;
import dev.rudra.portfolio.design.SiteTheme;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * A versioned set of design tokens for one identity. Versions are append-only:
 * saving creates (or replaces) a DRAFT, publishing promotes it, and rollback
 * copies an older version forward as a new PUBLISHED version.
 */
@Entity
@Table(name = "design_configurations")
public class DesignConfiguration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "identity_type", nullable = false, length = 32, updatable = false)
    private IdentityType identityType;

    @Column(name = "version_number", nullable = false, updatable = false)
    private int versionNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private DesignStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SiteTheme theme;

    @Enumerated(EnumType.STRING)
    @Column(name = "layout_width", nullable = false, length = 12)
    private LayoutWidth layoutWidth;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private MotionPreference motion;

    @Enumerated(EnumType.STRING)
    @Column(name = "nav_indicator", nullable = false, length = 12)
    private NavIndicator navIndicator;

    @Column(name = "nav_sticky", nullable = false)
    private boolean navSticky;

    @Column(name = "show_portrait", nullable = false)
    private boolean showPortrait;

    @Enumerated(EnumType.STRING)
    @Column(name = "image_treatment", nullable = false, length = 12)
    private ImageTreatment imageTreatment;

    @Column(length = 200)
    private String note;

    @Column(name = "created_by", nullable = false, length = 60, updatable = false)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected DesignConfiguration() {
    }

    public DesignConfiguration(IdentityType identityType, int versionNumber, DesignStatus status, String createdBy) {
        this.identityType = identityType;
        this.versionNumber = versionNumber;
        this.status = status;
        this.createdBy = createdBy;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    /** Copies all token values into a new, unsaved version. */
    public DesignConfiguration copyAs(int newVersion, DesignStatus newStatus, String by, String newNote) {
        DesignConfiguration copy = new DesignConfiguration(identityType, newVersion, newStatus, by);
        copy.theme = theme;
        copy.layoutWidth = layoutWidth;
        copy.motion = motion;
        copy.navIndicator = navIndicator;
        copy.navSticky = navSticky;
        copy.showPortrait = showPortrait;
        copy.imageTreatment = imageTreatment;
        copy.note = newNote;
        return copy;
    }

    public DesignTokens toTokens() {
        return new DesignTokens(theme, layoutWidth, motion, navIndicator, navSticky, showPortrait, imageTreatment, versionNumber);
    }

    public Long getId() { return id; }

    public IdentityType getIdentityType() { return identityType; }

    public int getVersionNumber() { return versionNumber; }

    public DesignStatus getStatus() { return status; }

    public void setStatus(DesignStatus status) { this.status = status; }

    public SiteTheme getTheme() { return theme; }

    public void setTheme(SiteTheme theme) { this.theme = theme; }

    public LayoutWidth getLayoutWidth() { return layoutWidth; }

    public void setLayoutWidth(LayoutWidth layoutWidth) { this.layoutWidth = layoutWidth; }

    public MotionPreference getMotion() { return motion; }

    public void setMotion(MotionPreference motion) { this.motion = motion; }

    public NavIndicator getNavIndicator() { return navIndicator; }

    public void setNavIndicator(NavIndicator navIndicator) { this.navIndicator = navIndicator; }

    public boolean isNavSticky() { return navSticky; }

    public void setNavSticky(boolean navSticky) { this.navSticky = navSticky; }

    public boolean isShowPortrait() { return showPortrait; }

    public void setShowPortrait(boolean showPortrait) { this.showPortrait = showPortrait; }

    public ImageTreatment getImageTreatment() { return imageTreatment; }

    public void setImageTreatment(ImageTreatment imageTreatment) { this.imageTreatment = imageTreatment; }

    public String getNote() { return note; }

    public void setNote(String note) { this.note = note; }

    public String getCreatedBy() { return createdBy; }

    public Instant getCreatedAt() { return createdAt; }
}
