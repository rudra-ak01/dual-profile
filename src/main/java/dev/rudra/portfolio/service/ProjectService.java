package dev.rudra.portfolio.service;

import dev.rudra.portfolio.dto.admin.ProjectForm;
import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.entity.MediaAsset;
import dev.rudra.portfolio.entity.Project;
import dev.rudra.portfolio.entity.ProjectImage;
import dev.rudra.portfolio.exception.BusinessRuleException;
import dev.rudra.portfolio.exception.NotFoundException;
import dev.rudra.portfolio.exception.StaleEditException;
import dev.rudra.portfolio.repository.ProjectImageRepository;
import dev.rudra.portfolio.repository.ProjectRepository;
import dev.rudra.portfolio.validation.TextBlocks;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/** Identity-specific project case studies and their images. */
@Service
public class ProjectService {

    private static final int MAX_IMAGES_PER_PROJECT = 12;

    private final ProjectRepository projects;
    private final ProjectImageRepository images;
    private final MediaStorageService media;
    private final ApplicationEventPublisher events;

    public ProjectService(ProjectRepository projects, ProjectImageRepository images, MediaStorageService media,
                          ApplicationEventPublisher events) {
        this.projects = projects;
        this.images = images;
        this.media = media;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<Project> list(IdentityType identity) {
        List<Project> list = projects.findByIdentityTypeOrderByDisplayOrderAscIdAsc(identity);
        list.forEach(p -> p.getImages().size()); // initialise for the admin list (open-in-view is off)
        return list;
    }

    /** Loads a project and checks that it belongs to the identity in the URL. */
    @Transactional(readOnly = true)
    public Project get(IdentityType identity, long id) {
        Project project = projects.findById(id)
                .filter(p -> p.getIdentityType() == identity)
                .orElseThrow(() -> new NotFoundException("Project not found"));
        project.getImages().size(); // initialise for the edit view
        return project;
    }

    @Transactional
    public Project create(IdentityType identity, ProjectForm form) {
        if (projects.existsByIdentityTypeAndSlug(identity, form.getSlug())) {
            throw new BusinessRuleException("Another project in this identity already uses the URL slug '" + form.getSlug() + "'.");
        }
        Project project = new Project(identity);
        apply(project, form);
        Project saved = projects.save(project);
        events.publishEvent(new ContentChangedEvent("projects"));
        return saved;
    }

    @Transactional
    public Project update(IdentityType identity, long id, ProjectForm form) {
        Project project = get(identity, id);
        if (project.getVersion() != form.getVersion()) {
            throw new StaleEditException();
        }
        if (!project.getSlug().equals(form.getSlug()) && projects.existsByIdentityTypeAndSlug(identity, form.getSlug())) {
            throw new BusinessRuleException("Another project in this identity already uses the URL slug '" + form.getSlug() + "'.");
        }
        apply(project, form);
        events.publishEvent(new ContentChangedEvent("projects"));
        return projects.save(project);
    }

    @Transactional
    public void delete(IdentityType identity, long id) {
        Project project = get(identity, id);
        List<MediaAsset> assets = project.getImages().stream().map(ProjectImage::getMediaAsset).toList();
        projects.delete(project);
        projects.flush();
        assets.forEach(media::delete);
        events.publishEvent(new ContentChangedEvent("projects"));
    }

    @Transactional
    public ProjectImage addImage(IdentityType identity, long projectId, MultipartFile file, String altText,
                                 String caption, String admin) {
        Project project = get(identity, projectId);
        if (altText == null || altText.isBlank() || altText.length() > 255) {
            throw new BusinessRuleException("Describe the image in the alternative text (up to 255 characters).");
        }
        if (caption != null && caption.length() > 255) {
            throw new BusinessRuleException("Captions are limited to 255 characters.");
        }
        if (project.getImages().size() >= MAX_IMAGES_PER_PROJECT) {
            throw new BusinessRuleException("A project can have at most " + MAX_IMAGES_PER_PROJECT + " images.");
        }
        MediaAsset asset = media.store(file, altText, admin);
        ProjectImage image = new ProjectImage(project, asset, altText.strip(), TextBlocks.clean(caption),
                project.getImages().size());
        project.getImages().add(image);
        events.publishEvent(new ContentChangedEvent("projects"));
        return images.save(image);
    }

    /** Swaps the file behind an image while keeping its caption, alt text and position. */
    @Transactional
    public ProjectImage replaceImage(IdentityType identity, long projectId, long imageId, MultipartFile file, String admin) {
        ProjectImage image = image(identity, projectId, imageId);
        MediaAsset previous = image.getMediaAsset();
        MediaAsset replacement = media.store(file, image.getAltText(), admin);
        image.setMediaAsset(replacement);
        images.saveAndFlush(image);
        media.delete(previous);
        events.publishEvent(new ContentChangedEvent("projects"));
        return image;
    }

    @Transactional
    public void updateImageText(IdentityType identity, long projectId, long imageId, String altText, String caption,
                                int displayOrder) {
        ProjectImage image = image(identity, projectId, imageId);
        if (altText == null || altText.isBlank() || altText.length() > 255) {
            throw new BusinessRuleException("Alternative text is required (up to 255 characters).");
        }
        if (caption != null && caption.length() > 255) {
            throw new BusinessRuleException("Captions are limited to 255 characters.");
        }
        image.setAltText(altText.strip());
        image.setCaption(TextBlocks.clean(caption));
        image.setDisplayOrder(Math.max(0, Math.min(displayOrder, 999)));
        events.publishEvent(new ContentChangedEvent("projects"));
    }

    @Transactional
    public void deleteImage(IdentityType identity, long projectId, long imageId) {
        ProjectImage image = image(identity, projectId, imageId);
        Project project = image.getProject();
        MediaAsset asset = image.getMediaAsset();
        project.getImages().remove(image);
        projects.saveAndFlush(project);
        media.delete(asset);
        events.publishEvent(new ContentChangedEvent("projects"));
    }

    private ProjectImage image(IdentityType identity, long projectId, long imageId) {
        Project project = get(identity, projectId);
        return project.getImages().stream()
                .filter(i -> i.getId().equals(imageId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Image not found"));
    }

    private static void apply(Project p, ProjectForm f) {
        p.setSlug(f.getSlug().strip());
        p.setTitle(f.getTitle().strip());
        p.setSummary(f.getSummary().strip());
        p.setProblemStatement(TextBlocks.clean(f.getProblemStatement()));
        p.setMotivation(TextBlocks.clean(f.getMotivation()));
        p.setArchitecture(TextBlocks.clean(f.getArchitecture()));
        p.setImplementationDetails(TextBlocks.clean(f.getImplementationDetails()));
        p.setChallenges(TextBlocks.clean(f.getChallenges()));
        p.setEngineeringDecisions(TextBlocks.clean(f.getEngineeringDecisions()));
        p.setOutcomes(TextBlocks.clean(f.getOutcomes()));
        p.setTechnologies(normaliseTechnologies(f.getTechnologies()));
        p.setRepositoryUrl(TextBlocks.clean(f.getRepositoryUrl()));
        p.setLiveUrl(TextBlocks.clean(f.getLiveUrl()));
        p.setFeatured(f.isFeatured());
        p.setDisplayOrder(f.getDisplayOrder());
        p.setPublished(f.isPublished());
    }

    static String normaliseTechnologies(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return Arrays.stream(raw.split(","))
                .map(String::strip)
                .filter(s -> !s.isEmpty())
                .distinct()
                .collect(Collectors.joining(", "));
    }
}
