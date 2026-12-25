/**
 * Administrator form objects.
 * <ul>
 *     <li>Forms never carry ids or identity types: those come from the URL path
 *     and are checked by the service, which prevents mass-assignment.</li>
 *     <li>{@code version} round-trips the optimistic-lock version so a stale tab
 *     cannot silently overwrite newer content.</li>
 * </ul>
 */
package dev.rudra.portfolio.dto.admin;
