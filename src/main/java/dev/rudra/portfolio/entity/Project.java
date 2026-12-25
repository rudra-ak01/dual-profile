package dev.rudra.portfolio.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** An engineering case study, owned by exactly one identity. */
@Entity
@Table(name = "projects")
public class Project extends AuditableEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "identity_type", nullable = false, length = 32, updatable = false)
    private IdentityType identityType;

    @Column(nullable = false, length = 80)
    private String slug;

    @Column(nullable = false, length = 140)
    private String title;

    @Column(nullable = false, length = 400)
    private String summary;

    @Column(name = "problem_statement")
    private String problemStatement;
    private String motivation;
    private String architecture;

    @Column(name = "implementation_details")
    private String implementationDetails;
    private String challenges;

    @Column(name = "engineering_decisions")
    private String engineeringDecisions;
    private String outcomes;

    @Column(length = 500)
    private String technologies;

    @Column(name = "repository_url", length = 500)
    private String repositoryUrl;

    @Column(name = "live_url", length = 500)
    private String liveUrl;

    @Column(nullable = false)
    private boolean featured;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @Column(nullable = false)
    private boolean published;

    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("displayOrder ASC, id ASC")
    private List<ProjectImage> images = new ArrayList<>();

    protected Project() {
    }

    public Project(IdentityType identityType) {
        this.identityType = identityType;
    }

    public List<String> getTechnologyList() {
        if (technologies == null || technologies.isBlank()) {
            return List.of();
        }
        return Arrays.stream(technologies.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    public IdentityType getIdentityType() { return identityType; }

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

    public List<ProjectImage> getImages() { return images; }
}
