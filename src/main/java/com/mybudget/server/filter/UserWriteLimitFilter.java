package com.mybudget.server.filter;

import com.mybudget.server.util.WriteLimits;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;
import java.util.function.ToIntFunction;

// Runs after the JWT filter, on the signed-in user's writes under /api/user/**:
// - at most WriteLimits.PER_MINUTE / PER_DAY writes per user (429 RATE_LIMITED);
// - a JSON body of at most MAX_JSON_BYTES (413 TOO_LARGE), so one record can not be huge.
//   Images go through the multipart upload, which has its own 10 MB limit.
public class UserWriteLimitFilter extends OncePerRequestFilter {

    public static final int MAX_JSON_BYTES = 32 * 1024;
    // a file import sends up to ImportRules.MAX_ROWS rows in one request
    public static final int MAX_IMPORT_JSON_BYTES = 1024 * 1024;
    public static final String IMPORT_PATH = "/api/user/import";

    private static final Set<String> WRITES = Set.of("POST", "PUT", "PATCH", "DELETE");

    private final WriteLimits limits = new WriteLimits();

    // the user's writes a day (by username)
    private final ToIntFunction<String> perDay;

    public UserWriteLimitFilter(ToIntFunction<String> perDay) {
        this.perDay = perDay;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !WRITES.contains(request.getMethod()) || !request.getServletPath().startsWith("/api/user/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            // not signed in: Spring Security answers 401 further on
            filterChain.doFilter(request, response);
            return;
        }

        long retryAfter = limits.tryWrite(auth.getName(), System.currentTimeMillis(), perDay.applyAsInt(auth.getName()));
        if (retryAfter > 0) {
            response.setHeader("Retry-After", String.valueOf(retryAfter));
            refuse(response, HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED");
            return;
        }

        String type = request.getContentType();
        if (type == null || !type.toLowerCase().startsWith("multipart/")) {
            int max = request.getServletPath().startsWith(IMPORT_PATH) ? MAX_IMPORT_JSON_BYTES : MAX_JSON_BYTES;
            if (request.getContentLengthLong() > max) {
                refuse(response, HttpStatus.PAYLOAD_TOO_LARGE, "TOO_LARGE");
                return;
            }
            // also a body sent without a length (chunked) stops at the limit
            request = new LimitedBodyRequest(request, max);
        }
        filterChain.doFilter(request, response);
    }

    private static void refuse(HttpServletResponse response, HttpStatus status, String code) throws IOException {
        response.setStatus(status.value());
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"code\":\"" + code + "\"}");
    }

    // A request whose body can not be read past `max` bytes (reading more fails as a bad request).
    static class LimitedBodyRequest extends HttpServletRequestWrapper {
        private final int max;

        LimitedBodyRequest(HttpServletRequest request, int max) {
            super(request);
            this.max = max;
        }

        @Override
        public ServletInputStream getInputStream() throws IOException {
            ServletInputStream in = super.getInputStream();
            return new ServletInputStream() {
                private long read = 0;

                @Override
                public int read() throws IOException {
                    int b = in.read();
                    if (b != -1 && ++read > max) throw new IOException("Request body too large");
                    return b;
                }

                @Override
                public int read(byte[] buf, int off, int len) throws IOException {
                    int n = in.read(buf, off, len);
                    if (n > 0 && (read += n) > max) throw new IOException("Request body too large");
                    return n;
                }

                @Override
                public boolean isFinished() {
                    return in.isFinished();
                }

                @Override
                public boolean isReady() {
                    return in.isReady();
                }

                @Override
                public void setReadListener(ReadListener listener) {
                    in.setReadListener(listener);
                }
            };
        }
    }
}