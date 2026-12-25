package dev.rudra.portfolio.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * A verified employment record. Shared by both identities; each identity can
 * hide it or add its own highlight without altering the shared record.
 */
@Entity
@Table(name = "experiences")
public class Experience extends AuditableEntity {

    @Column(nullable = false, length = 140)
    private String organization;

    @Column(name = "position_title", nullable = false, length = 140)
    private String positionTitle;

    @Column(name = "employment_type", length = 60)
    private String employmentType;

    @Column(length = 120)
    private String location;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "is_current", nullable = false)
    private boolean current;

    private String summary;
    private String responsibilities;
    private String accomplishments;

    @Column(name = "java_highlight")
    private String javaHighlight;

    @Column(name = "security_highlight")
    private String securityHighlight;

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

    public String highlightFor(IdentityType identity) {
        return identity == IdentityType.JAVA_BACKEND ? javaHighlight : securityHighlight;
    }

    public String getOrganization() { return organization; }

    public void setOrganization(String organization) { this.organization = organization; }

    public String getPositionTitle() { return positionTitle; }

    public void setPositionTitle(String positionTitle) { this.positionTitle = positionTitle; }

    public String getEmploymentType() { return employmentType; }

    public void setEmploymentType(String employmentType) { this.employmentType = employmentType; }

    public String getLocation() { return location; }

    public void setLocation(String location) { this.location = location; }

    public LocalDate getStartDate() { return startDate; }

    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getEndDate() { return endDate; }

    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

    public boolean isCurrent() { return current; }

    public void setCurrent(boolean current) { this.current = current; }

    public String getSummary() { return summary; }

    public void setSummary(String summary) { this.summary = summary; }

    public String getResponsibilities() { return responsibilities; }

    public void setResponsibilities(String responsibilities) { this.responsibilities = responsibilities; }

    public String getAccomplishments() { return accomplishments; }

    public void setAccomplishments(String accomplishments) { this.accomplishments = accomplishments; }

    public String getJavaHighlight() { return javaHighlight; }

    public void setJavaHighlight(String javaHighlight) { this.javaHighlight = javaHighlight; }

    public String getSecurityHighlight() { return securityHighlight; }

    public void setSecurityHighlight(String securityHighlight) { this.securityHighlight = securityHighlight; }

    public boolean isShowInJava() { return showInJava; }

    public void setShowInJava(boolean showInJava) { this.showInJava = showInJava; }

    public boolean isShowInSecurity() { return showInSecurity; }

    public void setShowInSecurity(boolean showInSecurity) { this.showInSecurity = showInSecurity; }

    public int getDisplayOrder() { return displayOrder; }

    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }

    public boolean isPublished() { return published; }

    public void setPublished(boolean published) { this.published = published; }
}
