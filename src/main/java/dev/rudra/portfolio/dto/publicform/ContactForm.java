package dev.rudra.portfolio.dto.publicform;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Public contact form. {@code website} is a honeypot that humans never see. */
public class ContactForm {

    @NotBlank(message = "Please add your name")
    @Size(max = 100)
    private String name;

    @NotBlank(message = "Please add an email address so I can reply")
    @Email(message = "That email address does not look right")
    @Size(max = 160)
    private String email;

    @NotBlank(message = "Please add a subject")
    @Size(max = 150)
    private String subject;

    @NotBlank(message = "Please write a message")
    @Size(min = 10, max = 5000, message = "Messages should be between 10 and 5000 characters")
    private String message;

    @Size(max = 200)
    private String website;

    @Size(max = 200)
    private String formToken;

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }

    public void setEmail(String email) { this.email = email; }

    public String getSubject() { return subject; }

    public void setSubject(String subject) { this.subject = subject; }

    public String getMessage() { return message; }

    public void setMessage(String message) { this.message = message; }

    public String getWebsite() { return website; }

    public void setWebsite(String website) { this.website = website; }

    public String getFormToken() { return formToken; }

    public void setFormToken(String formToken) { this.formToken = formToken; }
}
