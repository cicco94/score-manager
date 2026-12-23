package com.academy.scoremanager.logging;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.slf4j.event.Level;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Logs one line per HTTP call (caller, request, response) and puts its {@code traceId} in the MDC, so every
 * log written while serving the call carries the same id. The id is also returned in {@code X-Trace-Id}.
 *
 * <p>On Cloud Run the id is the one of the platform's own request log, received in {@code traceparent}.
 * Runs after ForwardedHeaderFilter, which sets the client address, and after the metrics filters.</p>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 2)
public class HttpLoggingFilter extends OncePerRequestFilter {

    static final String TRACE_ID = "traceId";
    static final String TRACE_ID_HEADER = "X-Trace-Id";
    static final int MAX_BODY = 2_000;

    private static final Logger log = LoggerFactory.getLogger(HttpLoggingFilter.class);
    private static final String TRACE_ID_ATTRIBUTE = HttpLoggingFilter.class.getName() + ".traceId";
    private static final Pattern TRACEPARENT = Pattern.compile("[0-9a-f]{2}-([0-9a-f]{32})-[0-9a-f]{16}-[0-9a-f]{2}.*");
    private static final Pattern CLOUD_TRACE = Pattern.compile("([0-9a-fA-F]{32})(?:/.*)?");
    private static final String INVALID_TRACE_ID = "0".repeat(32);

    /** The ERROR dispatch (error body of a 4xx/5xx) belongs to the same call: its logs need the traceId too. */
    @Override
    protected boolean shouldNotFilterErrorDispatch() {
        return false;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String traceId = traceId(request);
        MDC.put(TRACE_ID, traceId);
        try {
            if (request.getDispatcherType() == DispatcherType.ERROR) {
                chain.doFilter(request, response); // the call was already logged by the first dispatch
            } else {
                response.setHeader(TRACE_ID_HEADER, traceId);
                logCall(request, response, chain);
            }
        } finally {
            MDC.remove(TRACE_ID);
        }
    }

    private void logCall(HttpServletRequest request, HttpServletResponse response,
                         FilterChain chain) throws ServletException, IOException {
        long start = System.nanoTime();
        if (isApiDocs(request)) { // large static content: log the call without buffering its body
            Throwable failure = null;
            try {
                chain.doFilter(request, response);
            } catch (Throwable e) {
                failure = e;
                throw e;
            } finally {
                write(request, response, start, null, null, failure);
            }
            return;
        }

        var cachedRequest = new ContentCachingRequestWrapper(request, MAX_BODY + 1);
        var cachedResponse = new ContentCachingResponseWrapper(response);
        Throwable failure = null;
        try {
            chain.doFilter(cachedRequest, cachedResponse);
        } catch (Throwable e) {
            failure = e;
            throw e;
        } finally {
            write(request, cachedResponse, start,
                    body(cachedRequest.getContentAsByteArray()), body(cachedResponse.getContentAsByteArray()), failure);
            cachedResponse.copyBodyToResponse();
        }
    }

    private static void write(HttpServletRequest request, HttpServletResponse response, long start,
                              String requestBody, String responseBody, Throwable failure) {
        // when an exception escapes, the container sets the 500 only after the filters
        int status = failure != null ? HttpServletResponse.SC_INTERNAL_SERVER_ERROR : response.getStatus();
        long durationMs = (System.nanoTime() - start) / 1_000_000;

        Map<String, Object> caller = new LinkedHashMap<>();
        put(caller, "ip", request.getRemoteAddr());
        put(caller, "userAgent", request.getHeader(HttpHeaders.USER_AGENT));
        put(caller, "origin", request.getHeader(HttpHeaders.ORIGIN));
        put(caller, "referer", request.getHeader(HttpHeaders.REFERER));

        Map<String, Object> http = new LinkedHashMap<>();
        http.put("method", request.getMethod());
        http.put("path", request.getRequestURI());
        put(http, "query", request.getQueryString());
        http.put("status", status);
        http.put("durationMs", durationMs);
        http.put("caller", caller);
        put(http, "requestBody", requestBody);
        put(http, "responseBody", responseBody);

        String query = request.getQueryString() == null ? "" : "?" + request.getQueryString();
        log.atLevel(failure != null ? Level.ERROR : Level.INFO)
                .setCause(failure)
                .addKeyValue("http", http)
                .log("{} {}{} -> {} in {} ms, caller={}, request={}, response={}", request.getMethod(),
                        request.getRequestURI(), query, status, durationMs, caller, requestBody, responseBody);
    }

    private static String traceId(HttpServletRequest request) {
        if (request.getAttribute(TRACE_ID_ATTRIBUTE) instanceof String known) {
            return known;
        }
        String traceId = match(TRACEPARENT, request.getHeader("traceparent"));
        if (traceId == null) {
            traceId = match(CLOUD_TRACE, request.getHeader("X-Cloud-Trace-Context"));
        }
        if (traceId == null) {
            traceId = UUID.randomUUID().toString().replace("-", "");
        }
        request.setAttribute(TRACE_ID_ATTRIBUTE, traceId);
        return traceId;
    }

    private static String match(Pattern pattern, String header) {
        if (header == null) {
            return null;
        }
        Matcher matcher = pattern.matcher(header);
        return matcher.matches() && !INVALID_TRACE_ID.equals(matcher.group(1)) ? matcher.group(1).toLowerCase() : null;
    }

    private static boolean isApiDocs(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.startsWith("/swagger-ui") || path.startsWith("/v3/api-docs");
    }

    /** Body as a single log-safe line, cut at {@link #MAX_BODY} bytes; null when empty. */
    private static String body(byte[] content) {
        if (content.length == 0) {
            return null;
        }
        String text = new String(content, 0, Math.min(content.length, MAX_BODY), StandardCharsets.UTF_8)
                .replaceAll("\\p{Cntrl}+", " ");
        return content.length > MAX_BODY ? text + "...(truncated)" : text;
    }

    private static void put(Map<String, Object> map, String key, String value) {
        if (value != null) {
            map.put(key, value);
        }
    }
}
