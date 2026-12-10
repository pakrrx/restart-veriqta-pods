package parking;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stores the fastest completion time per level.
 *
 * GET  /api/best               -> {"0":12,"1":30,...}
 * POST /api/best (level, secs) -> 204 if recorded, 400 if the input is invalid
 *
 * Data is kept in memory per WildFly instance, so each pod has its own table
 * and it is cleared when the pod restarts.
 */
@WebServlet(urlPatterns = "/api/best")
public class BestTimesServlet extends HttpServlet {

    static final int MAX_LEVEL = 10;
    static final int MAX_SECONDS = 86_400;

    private final Map<Integer, Integer> best = new ConcurrentHashMap<>();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.setHeader("Cache-Control", "no-store");

        StringBuilder json = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<Integer, Integer> e : new TreeMap<>(best).entrySet()) {
            if (!first) {
                json.append(',');
            }
            json.append('"').append(e.getKey()).append("\":").append(e.getValue());
            first = false;
        }
        json.append('}');
        resp.getWriter().write(json.toString());
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Integer level = parseInt(req.getParameter("level"), 0, MAX_LEVEL);
        Integer secs = parseInt(req.getParameter("secs"), 0, MAX_SECONDS);
        if (level == null || secs == null) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "level and secs must be whole numbers in range");
            return;
        }
        best.merge(level, secs, Math::min);
        resp.setStatus(HttpServletResponse.SC_NO_CONTENT);
    }

    private static Integer parseInt(String value, int min, int max) {
        if (value == null) {
            return null;
        }
        try {
            int n = Integer.parseInt(value.trim());
            return (n >= min && n <= max) ? n : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
