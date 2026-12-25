package dev.rudra.portfolio.dto.admin;

import dev.rudra.portfolio.entity.PortfolioProfile;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class ProfileForm {

    @NotBlank
    @Size(max = 120)
    private String fullName;

    @NotBlank
    @Size(max = 60)
    private String shortName;

    /** Shown publicly only when filled in; leave empty to rely on the contact form. */
    @Email
    @Size(max = 160)
    private String publicEmail;

    @Size(max = 120)
    private String location;

    /** Optional; shown on the downloadable résumé only. Digits, spaces, +, -, ( ), dots. */
    @Pattern(regexp = "^$|^\\+?[0-9][0-9 ().-]{6,24}$", message = "Use digits, spaces and + - ( ) only, e.g. +91 98765 43210")
    private String phone;

    @Size(max = 2000)
    private String contactNote;

    private long version;

    public static ProfileForm from(PortfolioProfile p) {
        ProfileForm f = new ProfileForm();
        f.fullName = p.getFullName();
        f.shortName = p.getShortName();
        f.publicEmail = p.getPublicEmail();
        f.location = p.getLocation();
        f.phone = p.getPhone();
        f.contactNote = p.getContactNote();
        f.version = p.getVersion();
        return f;
    }

    public String getFullName() { return fullName; }

    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getShortName() { return shortName; }

    public void setShortName(String shortName) { this.shortName = shortName; }

    public String getPublicEmail() { return publicEmail; }

    public void setPublicEmail(String publicEmail) { this.publicEmail = publicEmail; }

    public String getLocation() { return location; }

    public void setLocation(String location) { this.location = location; }

    public String getPhone() { return phone; }

    public void setPhone(String phone) { this.phone = phone; }

    public String getContactNote() { return contactNote; }

    public void setContactNote(String contactNote) { this.contactNote = contactNote; }

    public long getVersion() { return version; }

    public void setVersion(long version) { this.version = version; }
}
