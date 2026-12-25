package dev.rudra.portfolio.dto.admin;

import dev.rudra.portfolio.entity.Education;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class EducationForm {

    @NotBlank
    @Size(max = 160)
    private String institution;

    @NotBlank
    @Size(max = 160)
    private String qualification;

    @Size(max = 160)
    private String fieldOfStudy;

    @Size(max = 120)
    private String location;

    @Min(1950)
    @Max(2100)
    private Integer startYear;

    @Min(1950)
    @Max(2100)
    private Integer endYear;

    @Size(max = 4000)
    private String details;

    private boolean showInJava = true;
    private boolean showInSecurity = true;

    @Min(0)
    @Max(9999)
    private int displayOrder;

    private boolean published = true;

    private long version;

    @AssertTrue(message = "End year cannot be before the start year")
    public boolean isYearRangeValid() {
        return startYear == null || endYear == null || endYear >= startYear;
    }

    public static EducationForm from(Education e) {
        EducationForm f = new EducationForm();
        f.institution = e.getInstitution();
        f.qualification = e.getQualification();
        f.fieldOfStudy = e.getFieldOfStudy();
        f.location = e.getLocation();
        f.startYear = e.getStartYear();
        f.endYear = e.getEndYear();
        f.details = e.getDetails();
        f.showInJava = e.isShowInJava();
        f.showInSecurity = e.isShowInSecurity();
        f.displayOrder = e.getDisplayOrder();
        f.published = e.isPublished();
        f.version = e.getVersion();
        return f;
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

    public long getVersion() { return version; }

    public void setVersion(long version) { this.version = version; }
}
