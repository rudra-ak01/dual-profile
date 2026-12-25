package dev.rudra.portfolio.service;

import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.entity.PublicationAction;
import dev.rudra.portfolio.entity.PublishedIdentityHistory;
import dev.rudra.portfolio.entity.SiteSettings;
import dev.rudra.portfolio.exception.BusinessRuleException;
import dev.rudra.portfolio.repository.PortfolioIdentityRepository;
import dev.rudra.portfolio.repository.PublishedIdentityHistoryRepository;
import dev.rudra.portfolio.repository.SiteSettingsRepository;
import dev.rudra.portfolio.repository.IdentityContentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IdentityPublicationServiceTest {

    @Mock SiteSettingsRepository siteSettings;
    @Mock PublishedIdentityHistoryRepository history;
    @Mock PortfolioIdentityRepository identities;
    @Mock IdentityContentRepository contents;
    @Mock DesignConfigurationService designs;
    @Mock ApplicationEventPublisher events;
    @InjectMocks IdentityPublicationService service;

    SiteSettings settings;

    @BeforeEach
    void setUp() {
        settings = new SiteSettings();
        settings.setActiveIdentity(IdentityType.JAVA_BACKEND);
        lenient().when(siteSettings.findForUpdate(SiteSettings.SINGLETON_ID)).thenReturn(Optional.of(settings));
        lenient().when(history.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void publishSwitchesIdentityRecordsHistoryAndInvalidatesCaches() {
        settings.setSelectedIdentity(IdentityType.CYBERSECURITY);
        PublishedIdentityHistory entry = service.publish(IdentityType.CYBERSECURITY, true, "admin");

        assertThat(settings.getActiveIdentity()).isEqualTo(IdentityType.CYBERSECURITY);
        assertThat(settings.getPreviousIdentity()).isEqualTo(IdentityType.JAVA_BACKEND);
        assertThat(settings.getSelectedIdentity()).isNull();
        assertThat(entry.getAction()).isEqualTo(PublicationAction.PUBLISH);
        assertThat(entry.getNewIdentity()).isEqualTo(IdentityType.CYBERSECURITY);
        ArgumentCaptor<Object> event = ArgumentCaptor.forClass(Object.class);
        verify(events).publishEvent(event.capture());
        assertThat(event.getValue()).isInstanceOf(ContentChangedEvent.class);
    }

    @Test
    void unconfirmedPublishChangesNothing() {
        assertThatThrownBy(() -> service.publish(IdentityType.CYBERSECURITY, false, "admin"))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(settings.getActiveIdentity()).isEqualTo(IdentityType.JAVA_BACKEND);
        verify(history, never()).save(any());
    }

    @Test
    void restorePreviousNeedsAPreviousIdentity() {
        assertThatThrownBy(() -> service.restorePrevious("admin")).isInstanceOf(BusinessRuleException.class);
        settings.setPreviousIdentity(IdentityType.CYBERSECURITY);
        PublishedIdentityHistory entry = service.restorePrevious("admin");
        assertThat(entry.getAction()).isEqualTo(PublicationAction.RESTORE);
        assertThat(settings.getActiveIdentity()).isEqualTo(IdentityType.CYBERSECURITY);
    }

    @Test
    void selectingTheActiveIdentityClearsTheSelection() {
        settings.setSelectedIdentity(IdentityType.CYBERSECURITY);
        service.select(IdentityType.JAVA_BACKEND, "admin");
        assertThat(settings.getSelectedIdentity()).isNull();
        when(siteSettings.findForUpdate(SiteSettings.SINGLETON_ID)).thenReturn(Optional.of(settings));
        service.select(IdentityType.CYBERSECURITY, "admin");
        assertThat(settings.getSelectedIdentity()).isEqualTo(IdentityType.CYBERSECURITY);
        assertThat(settings.getActiveIdentity()).isEqualTo(IdentityType.JAVA_BACKEND);
    }
}
