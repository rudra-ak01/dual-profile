package dev.rudra.portfolio.dto.admin;

import dev.rudra.portfolio.design.ImageTreatment;
import dev.rudra.portfolio.design.LayoutWidth;
import dev.rudra.portfolio.design.MotionPreference;
import dev.rudra.portfolio.design.NavIndicator;
import dev.rudra.portfolio.design.SiteTheme;
import dev.rudra.portfolio.entity.DesignConfiguration;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Every field is a predefined token; unknown values fail binding before reaching the service. */
public class DesignConfigForm {

    @NotNull private SiteTheme theme;
    @NotNull private LayoutWidth layoutWidth;
    @NotNull private MotionPreference motion;
    @NotNull private NavIndicator navIndicator;
    private boolean navSticky;
    private boolean showPortrait;
    @NotNull private ImageTreatment imageTreatment;

    @Size(max = 200)
    private String note;

    public static DesignConfigForm from(DesignConfiguration d) {
        DesignConfigForm f = new DesignConfigForm();
        f.theme = d.getTheme();
        f.layoutWidth = d.getLayoutWidth();
        f.motion = d.getMotion();
        f.navIndicator = d.getNavIndicator();
        f.navSticky = d.isNavSticky();
        f.showPortrait = d.isShowPortrait();
        f.imageTreatment = d.getImageTreatment();
        f.note = d.getNote();
        return f;
    }

    public void applyTo(DesignConfiguration d) {
        d.setTheme(theme);
        d.setLayoutWidth(layoutWidth);
        d.setMotion(motion);
        d.setNavIndicator(navIndicator);
        d.setNavSticky(navSticky);
        d.setShowPortrait(showPortrait);
        d.setImageTreatment(imageTreatment);
        d.setNote(note == null || note.isBlank() ? null : note.strip());
    }

    public SiteTheme getTheme() { return theme; }

    public void setTheme(SiteTheme theme) { this.theme = theme; }

    public LayoutWidth getLayoutWidth() { return layoutWidth; }

    public void setLayoutWidth(LayoutWidth layoutWidth) { this.layoutWidth = layoutWidth; }

    public MotionPreference getMotion() { return motion; }

    public void setMotion(MotionPreference motion) { this.motion = motion; }

    public NavIndicator getNavIndicator() { return navIndicator; }

    public void setNavIndicator(NavIndicator navIndicator) { this.navIndicator = navIndicator; }

    public boolean isNavSticky() { return navSticky; }

    public void setNavSticky(boolean navSticky) { this.navSticky = navSticky; }

    public boolean isShowPortrait() { return showPortrait; }

    public void setShowPortrait(boolean showPortrait) { this.showPortrait = showPortrait; }

    public ImageTreatment getImageTreatment() { return imageTreatment; }

    public void setImageTreatment(ImageTreatment imageTreatment) { this.imageTreatment = imageTreatment; }

    public String getNote() { return note; }

    public void setNote(String note) { this.note = note; }
}
