package dev.rudra.portfolio.dto.admin;

import dev.rudra.portfolio.entity.Experience;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class ExperienceForm {

    @NotBlank
    @Size(max = 140)
    private String organization;

    @NotBlank
    @Size(max = 140)
    private String positionTitle;

    @Size(max = 60)
    private String employmentType;

    @Size(max = 120)
    private String location;

    @NotNull
    @PastOrPresent
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;

    @PastOrPresent
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;

    private boolean current;

    @Size(max = 4000)
    private String summary;

    @Size(max = 6000)
    private String responsibilities;

    @Size(max = 6000)
    private String accomplishments;

    @Size(max = 1000)
    private String javaHighlight;

    @Size(max = 1000)
    private String securityHighlight;

    private boolean showInJava = true;
    private boolean showInSecurity = true;

    @Min(0)
    @Max(9999)
    private int displayOrder;

    private boolean published = true;

    private long version;

    @AssertTrue(message = "End date cannot be before the start date")
    public boolean isDateRangeValid() {
        return current || endDate == null || startDate == null || !endDate.isBefore(startDate);
    }

    @AssertTrue(message = "Enter an end date, or mark the role as current")
    public boolean isEndOrCurrent() {
        return current || endDate != null;
    }

    public static ExperienceForm from(Experience e) {
        ExperienceForm f = new ExperienceForm();
        f.organization = e.getOrganization();
        f.positionTitle = e.getPositionTitle();
        f.employmentType = e.getEmploymentType();
        f.location = e.getLocation();
        f.startDate = e.getStartDate();
        f.endDate = e.getEndDate();
        f.current = e.isCurrent();
        f.summary = e.getSummary();
        f.responsibilities = e.getResponsibilities();
        f.accomplishments = e.getAccomplishments();
        f.javaHighlight = e.getJavaHighlight();
        f.securityHighlight = e.getSecurityHighlight();
        f.showInJava = e.isShowInJava();
        f.showInSecurity = e.isShowInSecurity();
        f.displayOrder = e.getDisplayOrder();
        f.published = e.isPublished();
        f.version = e.getVersion();
        return f;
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

    public long getVersion() { return version; }

    public void setVersion(long version) { this.version = version; }
}
