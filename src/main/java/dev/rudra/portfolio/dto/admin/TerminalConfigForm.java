package dev.rudra.portfolio.dto.admin;

import dev.rudra.portfolio.entity.TerminalConfiguration;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class TerminalConfigForm {

    @NotBlank
    @Pattern(regexp = "[a-z0-9-]{1,24}", message = "Use 1-24 lowercase letters, digits or hyphens")
    private String promptUser;

    @NotBlank
    @Pattern(regexp = "[a-z0-9-]{1,24}", message = "Use 1-24 lowercase letters, digits or hyphens")
    private String promptHost;

    @NotBlank
    @Size(max = 400)
    private String welcomeMessage;

    private boolean welcomeAnimation;

    private long version;

    public static TerminalConfigForm from(TerminalConfiguration t) {
        TerminalConfigForm f = new TerminalConfigForm();
        f.promptUser = t.getPromptUser();
        f.promptHost = t.getPromptHost();
        f.welcomeMessage = t.getWelcomeMessage();
        f.welcomeAnimation = t.isWelcomeAnimation();
        f.version = t.getVersion();
        return f;
    }

    public String getPromptUser() { return promptUser; }

    public void setPromptUser(String promptUser) { this.promptUser = promptUser; }

    public String getPromptHost() { return promptHost; }

    public void setPromptHost(String promptHost) { this.promptHost = promptHost; }

    public String getWelcomeMessage() { return welcomeMessage; }

    public void setWelcomeMessage(String welcomeMessage) { this.welcomeMessage = welcomeMessage; }

    public boolean isWelcomeAnimation() { return welcomeAnimation; }

    public void setWelcomeAnimation(boolean welcomeAnimation) { this.welcomeAnimation = welcomeAnimation; }

    public long getVersion() { return version; }

    public void setVersion(long version) { this.version = version; }
}
