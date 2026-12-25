package dev.rudra.portfolio.service;

import dev.rudra.portfolio.dto.admin.ProfileForm;
import dev.rudra.portfolio.entity.MediaAsset;
import dev.rudra.portfolio.entity.PortfolioProfile;
import dev.rudra.portfolio.exception.StaleEditException;
import dev.rudra.portfolio.repository.PortfolioProfileRepository;
import dev.rudra.portfolio.validation.TextBlocks;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/** Shared profile information used by both identities. */
@Service
public class ProfileService {

    private final PortfolioProfileRepository repository;
    private final MediaStorageService media;
    private final ApplicationEventPublisher events;

    public ProfileService(PortfolioProfileRepository repository, MediaStorageService media,
                         ApplicationEventPublisher events) {
        this.repository = repository;
        this.media = media;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public PortfolioProfile get() {
        return repository.findById(PortfolioProfile.SINGLETON_ID)
                .orElseThrow(() -> new IllegalStateException("portfolio_profile row missing; check migrations"));
    }

    @Transactional
    public PortfolioProfile update(ProfileForm form) {
        PortfolioProfile profile = get();
        if (profile.getVersion() != form.getVersion()) {
            throw new StaleEditException();
        }
        profile.setFullName(form.getFullName().strip());
        profile.setShortName(form.getShortName().strip());
        profile.setPublicEmail(TextBlocks.clean(form.getPublicEmail()));
        profile.setLocation(TextBlocks.clean(form.getLocation()));
        profile.setPhone(TextBlocks.clean(form.getPhone()));
        profile.setContactNote(TextBlocks.clean(form.getContactNote()));
        events.publishEvent(new ContentChangedEvent("profile"));
        return repository.save(profile);
    }

    /** Uploads a new portrait and removes the replaced file. */
    @Transactional
    public void replaceProfileImage(MultipartFile file, String altText, String admin) {
        PortfolioProfile profile = get();
        MediaAsset previous = profile.getProfileImage();
        MediaAsset stored = media.store(file, altText, admin);
        profile.setProfileImage(stored);
        repository.saveAndFlush(profile);
        if (previous != null) {
            media.delete(previous);
        }
        events.publishEvent(new ContentChangedEvent("profile"));
    }

    @Transactional
    public void removeProfileImage() {
        PortfolioProfile profile = get();
        MediaAsset previous = profile.getProfileImage();
        if (previous != null) {
            profile.setProfileImage(null);
            repository.saveAndFlush(profile);
            media.delete(previous);
            events.publishEvent(new ContentChangedEvent("profile"));
        }
    }
}
