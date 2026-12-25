package dev.rudra.portfolio.service;

import dev.rudra.portfolio.dto.admin.IdentityContentForm;
import dev.rudra.portfolio.dto.admin.TerminalConfigForm;
import dev.rudra.portfolio.entity.IdentityContent;
import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.entity.TerminalConfiguration;
import dev.rudra.portfolio.exception.StaleEditException;
import dev.rudra.portfolio.repository.IdentityContentRepository;
import dev.rudra.portfolio.repository.PortfolioIdentityRepository;
import dev.rudra.portfolio.repository.TerminalConfigurationRepository;
import dev.rudra.portfolio.validation.TextBlocks;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Identity-specific editorial content and terminal presentation. Every
 * operation is keyed by the identity taken from the URL, and each identity
 * has its own row, so editing one can never overwrite the other.
 */
@Service
public class IdentityContentService {

    private final IdentityContentRepository contents;
    private final TerminalConfigurationRepository terminals;
    private final PortfolioIdentityRepository identities;
    private final ApplicationEventPublisher events;

    public IdentityContentService(IdentityContentRepository contents, TerminalConfigurationRepository terminals,
                                  PortfolioIdentityRepository identities, ApplicationEventPublisher events) {
        this.contents = contents;
        this.terminals = terminals;
        this.identities = identities;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public IdentityContent content(IdentityType identity) {
        return contents.findByIdentityType(identity)
                .orElseThrow(() -> new IllegalStateException("identity_content row missing for " + identity));
    }

    @Transactional(readOnly = true)
    public TerminalConfiguration terminal(IdentityType identity) {
        return terminals.findByIdentityType(identity)
                .orElseThrow(() -> new IllegalStateException("terminal_configurations row missing for " + identity));
    }

    @Transactional
    public IdentityContent updateContent(IdentityType identity, IdentityContentForm form) {
        IdentityContent content = content(identity);
        if (content.getVersion() != form.getVersion()) {
            throw new StaleEditException();
        }
        content.setHeroIntroduction(form.getHeroIntroduction().strip());
        content.setBiography(TextBlocks.clean(form.getBiography()));
        content.setInterests(TextBlocks.clean(form.getInterests()));
        content.setLearningJourney(TextBlocks.clean(form.getLearningJourney()));
        content.setExperienceIntro(TextBlocks.clean(form.getExperienceIntro()));
        content.setWorkIntro(TextBlocks.clean(form.getWorkIntro()));
        content.setTechnicalProfileIntro(TextBlocks.clean(form.getTechnicalProfileIntro()));
        content.setEducationIntro(TextBlocks.clean(form.getEducationIntro()));
        content.setContactIntro(TextBlocks.clean(form.getContactIntro()));
        content.setSeoTitle(TextBlocks.clean(form.getSeoTitle()));
        content.setSeoDescription(TextBlocks.clean(form.getSeoDescription()));
        content.setResumeHeadline(TextBlocks.clean(form.getResumeHeadline()));
        content.setResumeSummary(TextBlocks.clean(form.getResumeSummary()));
        touchIdentity(identity);
        events.publishEvent(new ContentChangedEvent("content:" + identity));
        return contents.save(content);
    }

    @Transactional
    public TerminalConfiguration updateTerminal(IdentityType identity, TerminalConfigForm form) {
        TerminalConfiguration terminal = terminal(identity);
        if (terminal.getVersion() != form.getVersion()) {
            throw new StaleEditException();
        }
        terminal.setPromptUser(form.getPromptUser());
        terminal.setPromptHost(form.getPromptHost());
        terminal.setWelcomeMessage(form.getWelcomeMessage().strip());
        terminal.setWelcomeAnimation(form.isWelcomeAnimation());
        touchIdentity(identity);
        events.publishEvent(new ContentChangedEvent("terminal:" + identity));
        return terminals.save(terminal);
    }

    void touchIdentity(IdentityType identity) {
        identities.findByIdentityType(identity).ifPresent(i -> i.touch());
    }
}
