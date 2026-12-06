package com.mybudget.server.filter;

import com.mybudget.server.modules.IdempotencyRecord;
import com.mybudget.server.services.IdempotencyStore;
import com.mybudget.server.util.IdempotencyKeys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

// The app's offline queue sends each new income, expense, transfer or sale with an
// Idempotency-Key. When the line breaks after the server saved it, the app sends it again:
// the same key gets the first answer back, and nothing is saved twice.
// - a key already done: the saved answer, the request is not run again
// - a key still running (two sends at once): 409 IN_PROGRESS, the app tries again later
// - no key: the request runs as before
public class IdempotencyFilter extends OncePerRequestFilter {
    private final IdempotencyStore store;

    public IdempotencyFilter(IdempotencyStore store) {
        this.store = store;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !IdempotencyKeys.applies(request.getMethod(), request.getRequestURI())
                || request.getHeader(IdempotencyKeys.HEADER) == null;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String key = request.getHeader(IdempotencyKeys.HEADER);
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken
                || !IdempotencyKeys.isValid(key)) {
            chain.doFilter(request, response);
            return;
        }
        String id = IdempotencyKeys.recordId(auth.getName(), key);

        IdempotencyRecord done = store.find(id);
        if (done != null) {
            if (IdempotencyRecord.DONE.equals(done.getStatus())) {
                replay(done, response);
            } else {
                inProgress(response);
            }
            return;
        }
        if (!store.start(id, auth.getName())) {
            inProgress(response);
            return;
        }

        ContentCachingResponseWrapper wrapper = new ContentCachingResponseWrapper(response);
        try {
            chain.doFilter(request, wrapper);
            int status = wrapper.getStatus();
            if (IdempotencyKeys.keep(status)) {
                String body = new String(wrapper.getContentAsByteArray(), StandardCharsets.UTF_8);
                store.finish(id, status, body, wrapper.getContentType());
            } else {
                store.forget(id);
            }
        } catch (IOException | ServletException | RuntimeException e) {
            store.forget(id);
            throw e;
        } finally {
            wrapper.copyBodyToResponse();
        }
    }

    private static void replay(IdempotencyRecord record, HttpServletResponse response) throws IOException {
        response.setStatus(record.getHttpStatus());
        response.setHeader("Idempotent-Replay", "true");
        if (record.getContentType() != null) response.setContentType(record.getContentType());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        if (record.getBody() != null) response.getWriter().write(record.getBody());
    }

    private static void inProgress(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_CONFLICT);
        response.setHeader("Retry-After", "5");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"code\":\"IN_PROGRESS\"}");
    }
}
