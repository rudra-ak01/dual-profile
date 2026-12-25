package dev.rudra.portfolio.dto.admin;

import dev.rudra.portfolio.entity.SocialPlatform;
import dev.rudra.portfolio.entity.SocialProfile;
import dev.rudra.portfolio.validation.HttpUrl;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class SocialProfileForm {

    @NotNull
    private SocialPlatform platform;

    @NotBlank
    @Size(max = 80)
    private String label;

    @NotBlank
    @HttpUrl(httpsOnly = true, message = "must be a full https:// address")
    private String url;

    private boolean visible = true;

    @Min(0)
    @Max(9999)
    private int displayOrder;

    public static SocialProfileForm from(SocialProfile s) {
        SocialProfileForm f = new SocialProfileForm();
        f.platform = s.getPlatform();
        f.label = s.getLabel();
        f.url = s.getUrl();
        f.visible = s.isVisible();
        f.displayOrder = s.getDisplayOrder();
        return f;
    }

    public SocialPlatform getPlatform() { return platform; }

    public void setPlatform(SocialPlatform platform) { this.platform = platform; }

    public String getLabel() { return label; }

    public void setLabel(String label) { this.label = label; }

    public String getUrl() { return url; }

    public void setUrl(String url) { this.url = url; }

    public boolean isVisible() { return visible; }

    public void setVisible(boolean visible) { this.visible = visible; }

    public int getDisplayOrder() { return displayOrder; }

    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
}
