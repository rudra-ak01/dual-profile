package dev.rudra.portfolio.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/** Presentation settings for an identity's hero terminal. Behaviour is fixed in code. */
@Entity
@Table(name = "terminal_configurations")
public class TerminalConfiguration extends AuditableEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "identity_type", nullable = false, unique = true, length = 32, updatable = false)
    private IdentityType identityType;

    @Column(name = "prompt_user", nullable = false, length = 24)
    private String promptUser;

    @Column(name = "prompt_host", nullable = false, length = 24)
    private String promptHost;

    @Column(name = "welcome_message", nullable = false)
    private String welcomeMessage;

    @Column(name = "welcome_animation", nullable = false)
    private boolean welcomeAnimation = true;

    protected TerminalConfiguration() {
    }

    public TerminalConfiguration(IdentityType identityType, String promptUser, String promptHost, String welcomeMessage) {
        this.identityType = identityType;
        this.promptUser = promptUser;
        this.promptHost = promptHost;
        this.welcomeMessage = welcomeMessage;
    }

    public IdentityType getIdentityType() {
        return identityType;
    }

    public String getPromptUser() {
        return promptUser;
    }

    public void setPromptUser(String promptUser) {
        this.promptUser = promptUser;
    }

    public String getPromptHost() {
        return promptHost;
    }

    public void setPromptHost(String promptHost) {
        this.promptHost = promptHost;
    }

    public String getWelcomeMessage() {
        return welcomeMessage;
    }

    public void setWelcomeMessage(String welcomeMessage) {
        this.welcomeMessage = welcomeMessage;
    }

    public boolean isWelcomeAnimation() {
        return welcomeAnimation;
    }

    public void setWelcomeAnimation(boolean welcomeAnimation) {
        this.welcomeAnimation = welcomeAnimation;
    }
}
