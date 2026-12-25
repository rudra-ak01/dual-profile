package dev.rudra.portfolio.service;

import dev.rudra.portfolio.dto.admin.SkillCategoryForm;
import dev.rudra.portfolio.dto.admin.SkillForm;
import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.entity.SkillCategory;
import dev.rudra.portfolio.entity.TechnicalSkill;
import dev.rudra.portfolio.exception.BusinessRuleException;
import dev.rudra.portfolio.exception.NotFoundException;
import dev.rudra.portfolio.repository.SkillCategoryRepository;
import dev.rudra.portfolio.repository.TechnicalSkillRepository;
import dev.rudra.portfolio.validation.TextBlocks;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Identity-specific technical profile: categories of competencies with evidence levels. */
@Service
public class SkillService {

    private final SkillCategoryRepository categories;
    private final TechnicalSkillRepository skills;
    private final ApplicationEventPublisher events;

    public SkillService(SkillCategoryRepository categories, TechnicalSkillRepository skills,
                        ApplicationEventPublisher events) {
        this.categories = categories;
        this.skills = skills;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<SkillCategory> categories(IdentityType identity) {
        List<SkillCategory> list = categories.findByIdentityTypeOrderByDisplayOrderAscNameAsc(identity);
        list.forEach(c -> c.getSkills().size());
        return list;
    }

    @Transactional(readOnly = true)
    public SkillCategory category(IdentityType identity, long id) {
        return categories.findById(id)
                .filter(c -> c.getIdentityType() == identity)
                .orElseThrow(() -> new NotFoundException("Category not found"));
    }

    @Transactional
    public SkillCategory createCategory(IdentityType identity, SkillCategoryForm form) {
        if (categories.existsByIdentityTypeAndNameIgnoreCase(identity, form.getName().strip())) {
            throw new BusinessRuleException("A category with that name already exists.");
        }
        SkillCategory category = new SkillCategory(identity);
        apply(category, form);
        events.publishEvent(new ContentChangedEvent("skills"));
        return categories.save(category);
    }

    @Transactional
    public SkillCategory updateCategory(IdentityType identity, long id, SkillCategoryForm form) {
        SkillCategory category = category(identity, id);
        if (!category.getName().equalsIgnoreCase(form.getName().strip())
                && categories.existsByIdentityTypeAndNameIgnoreCase(identity, form.getName().strip())) {
            throw new BusinessRuleException("A category with that name already exists.");
        }
        apply(category, form);
        events.publishEvent(new ContentChangedEvent("skills"));
        return category;
    }

    @Transactional
    public void deleteCategory(IdentityType identity, long id) {
        categories.delete(category(identity, id));
        events.publishEvent(new ContentChangedEvent("skills"));
    }

    @Transactional
    public TechnicalSkill addSkill(IdentityType identity, long categoryId, SkillForm form) {
        SkillCategory category = category(identity, categoryId);
        boolean duplicate = category.getSkills().stream().anyMatch(s -> s.getName().equalsIgnoreCase(form.getName().strip()));
        if (duplicate) {
            throw new BusinessRuleException("That competency is already listed in this category.");
        }
        TechnicalSkill skill = new TechnicalSkill(category);
        apply(skill, form);
        category.getSkills().add(skill);
        events.publishEvent(new ContentChangedEvent("skills"));
        return skills.save(skill);
    }

    @Transactional
    public void updateSkill(IdentityType identity, long categoryId, long skillId, SkillForm form) {
        TechnicalSkill skill = skill(identity, categoryId, skillId);
        apply(skill, form);
        events.publishEvent(new ContentChangedEvent("skills"));
    }

    @Transactional
    public void deleteSkill(IdentityType identity, long categoryId, long skillId) {
        TechnicalSkill skill = skill(identity, categoryId, skillId);
        skill.getCategory().getSkills().remove(skill);
        events.publishEvent(new ContentChangedEvent("skills"));
    }

    private TechnicalSkill skill(IdentityType identity, long categoryId, long skillId) {
        SkillCategory category = category(identity, categoryId);
        return category.getSkills().stream()
                .filter(s -> s.getId().equals(skillId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Competency not found"));
    }

    private static void apply(SkillCategory c, SkillCategoryForm f) {
        c.setName(f.getName().strip());
        c.setDescription(TextBlocks.clean(f.getDescription()));
        c.setDisplayOrder(f.getDisplayOrder());
    }

    private static void apply(TechnicalSkill s, SkillForm f) {
        s.setName(f.getName().strip());
        s.setContextNote(TextBlocks.clean(f.getContextNote()));
        s.setEvidenceLevel(f.getEvidenceLevel());
        s.setDisplayOrder(f.getDisplayOrder());
    }
}
