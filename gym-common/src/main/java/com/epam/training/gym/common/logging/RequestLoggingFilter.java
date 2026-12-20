package com.epam.training.gym.common.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.event.Level;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Logs two lines per call under the configured path: "started" and "completed" with status, duration and bodies.
 * Passwords, tokens and personal data are masked; 4xx are logged as WARN, 5xx as ERROR.
 */
public class RequestLoggingFilter extends HttpFilter {

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);

    static final int MAX_LOGGED_BODY = 1000;

    private final String pathPrefix;
    private final List<String> omittedBodyRoutes;
    private final List<String> maskedFields;
    /** The masked fields in a JSON body; null when nothing is masked. */
    private final Pattern sensitiveField;

    /**
     * @param pathPrefix         only the calls under this path are logged
     * @param omittedBodyRoutes  routes (as Spring matches them) whose request body is never logged,
     *                           because JSON can hide a password from the masking regex
     * @param maskedFields       names of the JSON fields and query parameters whose values are replaced by ***
     */
    public RequestLoggingFilter(String pathPrefix, List<String> omittedBodyRoutes, List<String> maskedFields) {
        this.pathPrefix = pathPrefix;
        this.omittedBodyRoutes = omittedBodyRoutes;
        this.maskedFields = maskedFields;
        // The value may hold escaped quotes and may be cut off at MAX_LOGGED_BODY without its closing quote
        this.sensitiveField = maskedFields.isEmpty() ? null : Pattern.compile(
                "(\"(?:" + maskedFields.stream().map(Pattern::quote).collect(Collectors.joining("|"))
                        + ")\"\\s*:\\s*)\"(?:\\\\.|[^\"\\\\])*+(?:\"|\\\\?$)");
    }

    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (!request.getRequestURI().startsWith(pathPrefix)) {
            chain.doFilter(request, response);
            return;
        }
        // Keep copies of the bodies for the log
        ContentCachingRequestWrapper cachedRequest = new ContentCachingRequestWrapper(request, MAX_LOGGED_BODY);
        ContentCachingResponseWrapper cachedResponse = new ContentCachingResponseWrapper(response);
        // Bodies are not read yet, so they are logged at the end
        log.info("REST {} started", endpointForLog(request));
        long start = System.nanoTime();
        try {
            chain.doFilter(cachedRequest, cachedResponse);
        } finally {
            logCall(cachedRequest, cachedResponse, (System.nanoTime() - start) / 1_000_000);
            // Without this the client gets an empty body
            cachedResponse.copyBodyToResponse();
        }
    }

    private void logCall(ContentCachingRequestWrapper request, ContentCachingResponseWrapper response,
                         long millis) {
        int status = response.getStatus();
        String endpoint = endpointForLog(request);
        Level level = status >= 500 ? Level.ERROR : status >= 400 ? Level.WARN : Level.INFO;

        log.atLevel(level).log("REST {} completed: {} in {} ms, request: {}, response: {}",
                endpoint, status, millis,
                // JSON can hide a password from the regex (escapes), so this body is never logged
                isBodyOmitted(request) ? "[omitted]" : forLog(request.getContentAsByteArray()),
                forLog(response.getContentAsByteArray()));
    }

    /** Uses the route Spring matched, not the raw URI, which may have extras like ";probe=1". */
    boolean isBodyOmitted(HttpServletRequest request) {
        Object route = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        return route != null && omittedBodyRoutes.contains(route);
    }

    /** Method, path and decoded query parameters; parameters named like a masked field are masked. */
    String endpointForLog(HttpServletRequest request) {
        Map<String, String[]> parameters = request.getParameterMap();
        String query = parameters.isEmpty() ? "" : "?" + parameters.entrySet().stream()
                .map(parameter -> parameter.getKey() + "="
                        + (isMasked(parameter.getKey())
                                ? "***" : String.join(",", parameter.getValue())))
                .collect(Collectors.joining("&"));
        return request.getMethod() + " " + request.getRequestURI() + query;
    }

    /** A body as one safe log line: sensitive fields masked, line breaks removed, cut if too long. */
    String forLog(byte[] body) {
        if (body.length == 0) {
            return "-";
        }
        String text = new String(body, StandardCharsets.UTF_8).replaceAll("[\\r\\n]+", " ");
        String masked = sensitiveField == null ? text : sensitiveField.matcher(text).replaceAll("$1\"***\"");
        return masked.length() > MAX_LOGGED_BODY ? masked.substring(0, MAX_LOGGED_BODY) + "..." : masked;
    }

    private boolean isMasked(String parameterName) {
        String name = parameterName.toLowerCase(Locale.ROOT);
        return maskedFields.stream().anyMatch(field -> name.contains(field.toLowerCase(Locale.ROOT)));
    }

}
