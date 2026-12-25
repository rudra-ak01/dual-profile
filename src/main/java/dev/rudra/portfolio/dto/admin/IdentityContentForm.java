package dev.rudra.portfolio.dto.admin;

import dev.rudra.portfolio.entity.IdentityContent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class IdentityContentForm {

    @NotBlank(message = "The hero introduction is required")
    @Size(max = 600)
    private String heroIntroduction;

    @Size(max = 10000)
    private String biography;

    @Size(max = 5000)
    private String interests;

    @Size(max = 10000)
    private String learningJourney;

    @Size(max = 2000)
    private String experienceIntro;

    @Size(max = 2000)
    private String workIntro;

    @Size(max = 2000)
    private String technicalProfileIntro;

    @Size(max = 2000)
    private String educationIntro;

    @Size(max = 2000)
    private String contactIntro;

    @Size(max = 70)
    private String seoTitle;

    @Size(max = 170)
    private String seoDescription;

    @Size(max = 100)
    private String resumeHeadline;

    @Size(max = 1200)
    private String resumeSummary;

    private long version;

    public static IdentityContentForm from(IdentityContent c) {
        IdentityContentForm f = new IdentityContentForm();
        f.heroIntroduction = c.getHeroIntroduction();
        f.biography = c.getBiography();
        f.interests = c.getInterests();
        f.learningJourney = c.getLearningJourney();
        f.experienceIntro = c.getExperienceIntro();
        f.workIntro = c.getWorkIntro();
        f.technicalProfileIntro = c.getTechnicalProfileIntro();
        f.educationIntro = c.getEducationIntro();
        f.contactIntro = c.getContactIntro();
        f.seoTitle = c.getSeoTitle();
        f.seoDescription = c.getSeoDescription();
        f.resumeHeadline = c.getResumeHeadline();
        f.resumeSummary = c.getResumeSummary();
        f.version = c.getVersion();
        return f;
    }

    public String getHeroIntroduction() { return heroIntroduction; }

    public void setHeroIntroduction(String heroIntroduction) { this.heroIntroduction = heroIntroduction; }

    public String getBiography() { return biography; }

    public void setBiography(String biography) { this.biography = biography; }

    public String getInterests() { return interests; }

    public void setInterests(String interests) { this.interests = interests; }

    public String getLearningJourney() { return learningJourney; }

    public void setLearningJourney(String learningJourney) { this.learningJourney = learningJourney; }

    public String getExperienceIntro() { return experienceIntro; }

    public void setExperienceIntro(String experienceIntro) { this.experienceIntro = experienceIntro; }

    public String getWorkIntro() { return workIntro; }

    public void setWorkIntro(String workIntro) { this.workIntro = workIntro; }

    public String getTechnicalProfileIntro() { return technicalProfileIntro; }

    public void setTechnicalProfileIntro(String technicalProfileIntro) { this.technicalProfileIntro = technicalProfileIntro; }

    public String getEducationIntro() { return educationIntro; }

    public void setEducationIntro(String educationIntro) { this.educationIntro = educationIntro; }

    public String getContactIntro() { return contactIntro; }

    public void setContactIntro(String contactIntro) { this.contactIntro = contactIntro; }

    public String getSeoTitle() { return seoTitle; }

    public void setSeoTitle(String seoTitle) { this.seoTitle = seoTitle; }

    public String getResumeHeadline() { return resumeHeadline; }

    public void setResumeHeadline(String resumeHeadline) { this.resumeHeadline = resumeHeadline; }

    public String getResumeSummary() { return resumeSummary; }

    public void setResumeSummary(String resumeSummary) { this.resumeSummary = resumeSummary; }

    public String getSeoDescription() { return seoDescription; }

    public void setSeoDescription(String seoDescription) { this.seoDescription = seoDescription; }

    public long getVersion() { return version; }

    public void setVersion(long version) { this.version = version; }
}
