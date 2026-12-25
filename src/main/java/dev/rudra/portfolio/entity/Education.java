package dev.rudra.portfolio.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** A verified academic record, shared by both identities. */
@Entity
@Table(name = "education")
public class Education extends AuditableEntity {

    @Column(nullable = false, length = 160)
    private String institution;

    @Column(nullable = false, length = 160)
    private String qualification;

    @Column(name = "field_of_study", length = 160)
    private String fieldOfStudy;

    @Column(length = 120)
    private String location;

    @Column(name = "start_year")
    private Integer startYear;

    @Column(name = "end_year")
    private Integer endYear;

    private String details;

    @Column(name = "show_in_java", nullable = false)
    private boolean showInJava = true;

    @Column(name = "show_in_security", nullable = false)
    private boolean showInSecurity = true;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @Column(nullable = false)
    private boolean published = true;

    public boolean isVisibleIn(IdentityType identity) {
        return identity == IdentityType.JAVA_BACKEND ? showInJava : showInSecurity;
    }

    public String getInstitution() { return institution; }

    public void setInstitution(String institution) { this.institution = institution; }

    public String getQualification() { return qualification; }

    public void setQualification(String qualification) { this.qualification = qualification; }

    public String getFieldOfStudy() { return fieldOfStudy; }

    public void setFieldOfStudy(String fieldOfStudy) { this.fieldOfStudy = fieldOfStudy; }

    public String getLocation() { return location; }

    public void setLocation(String location) { this.location = location; }

    public Integer getStartYear() { return startYear; }

    public void setStartYear(Integer startYear) { this.startYear = startYear; }

    public Integer getEndYear() { return endYear; }

    public void setEndYear(Integer endYear) { this.endYear = endYear; }

    public String getDetails() { return details; }

    public void setDetails(String details) { this.details = details; }

    public boolean isShowInJava() { return showInJava; }

    public void setShowInJava(boolean showInJava) { this.showInJava = showInJava; }

    public boolean isShowInSecurity() { return showInSecurity; }

    public void setShowInSecurity(boolean showInSecurity) { this.showInSecurity = showInSecurity; }

    public int getDisplayOrder() { return displayOrder; }

    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }

    public boolean isPublished() { return published; }

    public void setPublished(boolean published) { this.published = published; }
}
