package dev.rudra.portfolio.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Typed application settings under the {@code portfolio.*} prefix. */
@ConfigurationProperties(prefix = "portfolio")
public record PortfolioProperties(
        @DefaultValue Site site,
        @DefaultValue Media media,
        @DefaultValue Contact contact,
        @DefaultValue Security security,
        @DefaultValue AdminBootstrap adminBootstrap) {

    /**
     * @param baseUrl canonical public origin, e.g. {@code https://rudra.dev}. Used for canonical
     *                URLs, Open Graph and the sitemap. The admin setting overrides it.
     */
    public record Site(@DefaultValue("") String baseUrl) {
    }

    public record Media(@DefaultValue("./data/uploads") String storageDir,
                        @DefaultValue("5242880") long maxFileSizeBytes,
                        @DefaultValue("8000") int maxImageDimension) {
    }

    public record Contact(@DefaultValue("3") int minSecondsBeforeSubmit,
                          @DefaultValue("120") int maxTokenAgeMinutes,
                          @DefaultValue("5") int maxMessagesPerHour) {
    }

    public record Security(@DefaultValue("5") int maxFailedLogins,
                           @DefaultValue("15") int lockMinutes,
                           @DefaultValue("20") int maxFailedLoginsPerIp) {
    }

    /** One-time provisioning of the first administrator from environment variables. */
    public record AdminBootstrap(@DefaultValue("") String username,
                                 @DefaultValue("") String password) {
    }
}
