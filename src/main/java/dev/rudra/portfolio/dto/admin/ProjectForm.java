package dev.rudra.portfolio.dto.admin;

import dev.rudra.portfolio.entity.Project;
import dev.rudra.portfolio.validation.HttpUrl;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class ProjectForm {

    @NotBlank
    @Size(max = 80)
    @Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*", message = "Use lowercase words separated by hyphens, e.g. order-service")
    private String slug;

    @NotBlank
    @Size(max = 140)
    private String title;

    @NotBlank
    @Size(max = 400)
    private String summary;

    @Size(max = 10000)
    private String problemStatement;

    @Size(max = 10000)
    private String motivation;

    @Size(max = 10000)
    private String architecture;

    @Size(max = 10000)
    private String implementationDetails;

    @Size(max = 10000)
    private String challenges;

    @Size(max = 10000)
    private String engineeringDecisions;

    @Size(max = 10000)
    private String outcomes;

    @Size(max = 500)
    private String technologies;

    @HttpUrl
    private String repositoryUrl;

    @HttpUrl
    private String liveUrl;

    private boolean featured;

    @Min(0)
    @Max(9999)
    private int displayOrder;

    private boolean published;

    private long version;

    public static ProjectForm from(Project p) {
        ProjectForm f = new ProjectForm();
        f.slug = p.getSlug();
        f.title = p.getTitle();
        f.summary = p.getSummary();
        f.problemStatement = p.getProblemStatement();
        f.motivation = p.getMotivation();
        f.architecture = p.getArchitecture();
        f.implementationDetails = p.getImplementationDetails();
        f.challenges = p.getChallenges();
        f.engineeringDecisions = p.getEngineeringDecisions();
        f.outcomes = p.getOutcomes();
        f.technologies = p.getTechnologies();
        f.repositoryUrl = p.getRepositoryUrl();
        f.liveUrl = p.getLiveUrl();
        f.featured = p.isFeatured();
        f.displayOrder = p.getDisplayOrder();
        f.published = p.isPublished();
        f.version = p.getVersion();
        return f;
    }

    public String getSlug() { return slug; }

    public void setSlug(String slug) { this.slug = slug; }

    public String getTitle() { return title; }

    public void setTitle(String title) { this.title = title; }

    public String getSummary() { return summary; }

    public void setSummary(String summary) { this.summary = summary; }

    public String getProblemStatement() { return problemStatement; }

    public void setProblemStatement(String problemStatement) { this.problemStatement = problemStatement; }

    public String getMotivation() { return motivation; }

    public void setMotivation(String motivation) { this.motivation = motivation; }

    public String getArchitecture() { return architecture; }

    public void setArchitecture(String architecture) { this.architecture = architecture; }

    public String getImplementationDetails() { return implementationDetails; }

    public void setImplementationDetails(String implementationDetails) { this.implementationDetails = implementationDetails; }

    public String getChallenges() { return challenges; }

    public void setChallenges(String challenges) { this.challenges = challenges; }

    public String getEngineeringDecisions() { return engineeringDecisions; }

    public void setEngineeringDecisions(String engineeringDecisions) { this.engineeringDecisions = engineeringDecisions; }

    public String getOutcomes() { return outcomes; }

    public void setOutcomes(String outcomes) { this.outcomes = outcomes; }

    public String getTechnologies() { return technologies; }

    public void setTechnologies(String technologies) { this.technologies = technologies; }

    public String getRepositoryUrl() { return repositoryUrl; }

    public void setRepositoryUrl(String repositoryUrl) { this.repositoryUrl = repositoryUrl; }

    public String getLiveUrl() { return liveUrl; }

    public void setLiveUrl(String liveUrl) { this.liveUrl = liveUrl; }

    public boolean isFeatured() { return featured; }

    public void setFeatured(boolean featured) { this.featured = featured; }

    public int getDisplayOrder() { return displayOrder; }

    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }

    public boolean isPublished() { return published; }

    public void setPublished(boolean published) { this.published = published; }

    public long getVersion() { return version; }

    public void setVersion(long version) { this.version = version; }
}
