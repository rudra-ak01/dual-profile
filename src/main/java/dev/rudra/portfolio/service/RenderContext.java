package dev.rudra.portfolio.service;

import dev.rudra.portfolio.design.DesignTokens;
import dev.rudra.portfolio.entity.IdentityType;

/**
 * Which identity and design a request renders. For visitors this is always the
 * published identity with its published design; {@code preview} is true only
 * for an administrator who started a preview.
 */
public record RenderContext(IdentityType identity, DesignTokens design, boolean preview, boolean draftDesign) {

    public String view(String page) {
        return identity.view(page);
    }

    public boolean isJava() {
        return identity == IdentityType.JAVA_BACKEND;
    }

    public String assetKey() {
        return identity.getAssetKey();
    }
}
