package dev.rudra.portfolio.service;

import dev.rudra.portfolio.dto.admin.SocialProfileForm;
import dev.rudra.portfolio.entity.SocialProfile;
import dev.rudra.portfolio.exception.NotFoundException;
import dev.rudra.portfolio.repository.SocialProfileRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SocialProfileService {

    private final SocialProfileRepository repository;
    private final ApplicationEventPublisher events;

    public SocialProfileService(SocialProfileRepository repository, ApplicationEventPublisher events) {
        this.repository = repository;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<SocialProfile> all() {
        return repository.findAllByOrderByDisplayOrderAscIdAsc();
    }

    @Transactional(readOnly = true)
    public SocialProfile get(long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Profile link not found"));
    }

    @Transactional
    public SocialProfile create(SocialProfileForm form) {
        SocialProfile profile = new SocialProfile();
        apply(profile, form);
        events.publishEvent(new ContentChangedEvent("social"));
        return repository.save(profile);
    }

    @Transactional
    public SocialProfile update(long id, SocialProfileForm form) {
        SocialProfile profile = get(id);
        apply(profile, form);
        events.publishEvent(new ContentChangedEvent("social"));
        return profile;
    }

    @Transactional
    public void delete(long id) {
        repository.delete(get(id));
        events.publishEvent(new ContentChangedEvent("social"));
    }

    private static void apply(SocialProfile p, SocialProfileForm f) {
        p.setPlatform(f.getPlatform());
        p.setLabel(f.getLabel().strip());
        p.setUrl(f.getUrl().strip());
        p.setVisible(f.isVisible());
        p.setDisplayOrder(f.getDisplayOrder());
    }
}
