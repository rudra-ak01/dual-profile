package dev.rudra.portfolio.service;

import dev.rudra.portfolio.dto.admin.EducationForm;
import dev.rudra.portfolio.dto.admin.ExperienceForm;
import dev.rudra.portfolio.entity.Education;
import dev.rudra.portfolio.entity.Experience;
import dev.rudra.portfolio.exception.NotFoundException;
import dev.rudra.portfolio.exception.StaleEditException;
import dev.rudra.portfolio.repository.EducationRepository;
import dev.rudra.portfolio.repository.ExperienceRepository;
import dev.rudra.portfolio.validation.TextBlocks;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Shared, verified employment and education records. */
@Service
public class CareerService {

    private final ExperienceRepository experiences;
    private final EducationRepository education;
    private final ApplicationEventPublisher events;

    public CareerService(ExperienceRepository experiences, EducationRepository education,
                         ApplicationEventPublisher events) {
        this.experiences = experiences;
        this.education = education;
        this.events = events;
    }

    // ---------------- Experience ----------------

    @Transactional(readOnly = true)
    public List<Experience> experiences() {
        return experiences.findAllByOrderByDisplayOrderAscStartDateDesc();
    }

    @Transactional(readOnly = true)
    public Experience experience(long id) {
        return experiences.findById(id).orElseThrow(() -> new NotFoundException("Experience not found"));
    }

    @Transactional
    public Experience createExperience(ExperienceForm form) {
        Experience e = new Experience();
        apply(e, form);
        events.publishEvent(new ContentChangedEvent("experience"));
        return experiences.save(e);
    }

    @Transactional
    public Experience updateExperience(long id, ExperienceForm form) {
        Experience e = experience(id);
        if (e.getVersion() != form.getVersion()) {
            throw new StaleEditException();
        }
        apply(e, form);
        events.publishEvent(new ContentChangedEvent("experience"));
        return experiences.save(e);
    }

    @Transactional
    public void deleteExperience(long id) {
        experiences.delete(experience(id));
        events.publishEvent(new ContentChangedEvent("experience"));
    }

    private static void apply(Experience e, ExperienceForm f) {
        e.setOrganization(f.getOrganization().strip());
        e.setPositionTitle(f.getPositionTitle().strip());
        e.setEmploymentType(TextBlocks.clean(f.getEmploymentType()));
        e.setLocation(TextBlocks.clean(f.getLocation()));
        e.setStartDate(f.getStartDate());
        e.setCurrent(f.isCurrent());
        e.setEndDate(f.isCurrent() ? null : f.getEndDate());
        e.setSummary(TextBlocks.clean(f.getSummary()));
        e.setResponsibilities(TextBlocks.clean(f.getResponsibilities()));
        e.setAccomplishments(TextBlocks.clean(f.getAccomplishments()));
        e.setJavaHighlight(TextBlocks.clean(f.getJavaHighlight()));
        e.setSecurityHighlight(TextBlocks.clean(f.getSecurityHighlight()));
        e.setShowInJava(f.isShowInJava());
        e.setShowInSecurity(f.isShowInSecurity());
        e.setDisplayOrder(f.getDisplayOrder());
        e.setPublished(f.isPublished());
    }

    // ---------------- Education ----------------

    @Transactional(readOnly = true)
    public List<Education> educationRecords() {
        return education.findAllByOrderByDisplayOrderAscEndYearDesc();
    }

    @Transactional(readOnly = true)
    public Education educationRecord(long id) {
        return education.findById(id).orElseThrow(() -> new NotFoundException("Education record not found"));
    }

    @Transactional
    public Education createEducation(EducationForm form) {
        Education e = new Education();
        apply(e, form);
        events.publishEvent(new ContentChangedEvent("education"));
        return education.save(e);
    }

    @Transactional
    public Education updateEducation(long id, EducationForm form) {
        Education e = educationRecord(id);
        if (e.getVersion() != form.getVersion()) {
            throw new StaleEditException();
        }
        apply(e, form);
        events.publishEvent(new ContentChangedEvent("education"));
        return education.save(e);
    }

    @Transactional
    public void deleteEducation(long id) {
        education.delete(educationRecord(id));
        events.publishEvent(new ContentChangedEvent("education"));
    }

    private static void apply(Education e, EducationForm f) {
        e.setInstitution(f.getInstitution().strip());
        e.setQualification(f.getQualification().strip());
        e.setFieldOfStudy(TextBlocks.clean(f.getFieldOfStudy()));
        e.setLocation(TextBlocks.clean(f.getLocation()));
        e.setStartYear(f.getStartYear());
        e.setEndYear(f.getEndYear());
        e.setDetails(TextBlocks.clean(f.getDetails()));
        e.setShowInJava(f.isShowInJava());
        e.setShowInSecurity(f.isShowInSecurity());
        e.setDisplayOrder(f.getDisplayOrder());
        e.setPublished(f.isPublished());
    }
}
