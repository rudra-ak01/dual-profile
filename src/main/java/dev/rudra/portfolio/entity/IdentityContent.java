package dev.rudra.portfolio.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/** Editorial content belonging to exactly one identity. */
@Entity
@Table(name = "identity_content")
public class IdentityContent extends AuditableEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "identity_type", nullable = false, unique = true, length = 32, updatable = false)
    private IdentityType identityType;

    @Column(name = "hero_introduction", nullable = false)
    private String heroIntroduction;

    private String biography;
    private String interests;

    @Column(name = "learning_journey")
    private String learningJourney;

    @Column(name = "experience_intro")
    private String experienceIntro;

    @Column(name = "work_intro")
    private String workIntro;

    @Column(name = "technical_profile_intro")
    private String technicalProfileIntro;

    @Column(name = "education_intro")
    private String educationIntro;

    @Column(name = "contact_intro")
    private String contactIntro;

    @Column(name = "seo_title", length = 70)
    private String seoTitle;

    @Column(name = "seo_description", length = 170)
    private String seoDescription;

    /** Job title at the top of the résumé; the identity label is used when empty. */
    @Column(name = "resume_headline", length = 100)
    private String resumeHeadline;

    /** Professional summary on the résumé; the hero introduction is used when empty. */
    @Column(name = "resume_summary", length = 1200)
    private String resumeSummary;

    protected IdentityContent() {
    }

    public IdentityContent(IdentityType identityType, String heroIntroduction) {
        this.identityType = identityType;
        this.heroIntroduction = heroIntroduction;
    }

    public IdentityType getIdentityType() {
        return identityType;
    }

    public String getHeroIntroduction() {
        return heroIntroduction;
    }

    public void setHeroIntroduction(String heroIntroduction) {
        this.heroIntroduction = heroIntroduction;
    }

    public String getBiography() {
        return biography;
    }

    public void setBiography(String biography) {
        this.biography = biography;
    }

    public String getInterests() {
        return interests;
    }

    public void setInterests(String interests) {
        this.interests = interests;
    }

    public String getLearningJourney() {
        return learningJourney;
    }

    public void setLearningJourney(String learningJourney) {
        this.learningJourney = learningJourney;
    }

    public String getExperienceIntro() {
        return experienceIntro;
    }

    public void setExperienceIntro(String experienceIntro) {
        this.experienceIntro = experienceIntro;
    }

    public String getWorkIntro() {
        return workIntro;
    }

    public void setWorkIntro(String workIntro) {
        this.workIntro = workIntro;
    }

    public String getTechnicalProfileIntro() {
        return technicalProfileIntro;
    }

    public void setTechnicalProfileIntro(String technicalProfileIntro) {
        this.technicalProfileIntro = technicalProfileIntro;
    }

    public String getEducationIntro() {
        return educationIntro;
    }

    public void setEducationIntro(String educationIntro) {
        this.educationIntro = educationIntro;
    }

    public String getContactIntro() {
        return contactIntro;
    }

    public void setContactIntro(String contactIntro) {
        this.contactIntro = contactIntro;
    }

    public String getSeoTitle() {
        return seoTitle;
    }

    public void setSeoTitle(String seoTitle) {
        this.seoTitle = seoTitle;
    }

    public String getResumeHeadline() {
        return resumeHeadline;
    }

    public void setResumeHeadline(String resumeHeadline) {
        this.resumeHeadline = resumeHeadline;
    }

    public String getResumeSummary() {
        return resumeSummary;
    }

    public void setResumeSummary(String resumeSummary) {
        this.resumeSummary = resumeSummary;
    }

    public String getSeoDescription() {
        return seoDescription;
    }

    public void setSeoDescription(String seoDescription) {
        this.seoDescription = seoDescription;
    }
}
