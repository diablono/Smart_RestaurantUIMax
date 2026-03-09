package controller.realtime;

import jakarta.servlet.AsyncContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import service.RealtimeEventBus;

@WebServlet(urlPatterns = "/events/*", asyncSupported = true)
public class RealtimeEventsController extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("text/event-stream");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("Connection", "keep-alive");

        String pathInfo = request.getPathInfo();
        String channel = (pathInfo == null || pathInfo.length() <= 1) ? "global" : pathInfo.substring(1);

        AsyncContext asyncContext = request.startAsync();
        asyncContext.setTimeout(0);

        RealtimeEventBus.subscribe(channel, asyncContext);

        asyncContext.addListener(new jakarta.servlet.AsyncListener() {
            @Override
            public void onComplete(jakarta.servlet.AsyncEvent event) {
                RealtimeEventBus.unsubscribe(channel, asyncContext);
            }

            @Override
            public void onTimeout(jakarta.servlet.AsyncEvent event) {
                RealtimeEventBus.unsubscribe(channel, asyncContext);
            }

            @Override
            public void onError(jakarta.servlet.AsyncEvent event) {
                RealtimeEventBus.unsubscribe(channel, asyncContext);
            }

            @Override
            public void onStartAsync(jakarta.servlet.AsyncEvent event) {
            }
        });
    }
}
