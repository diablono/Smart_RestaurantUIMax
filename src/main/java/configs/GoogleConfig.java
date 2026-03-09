/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package configs;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;


public class GoogleConfig {

    private static final String DEFAULT_GOOGLE_CLIENT_ID =
            "CHANGE_ME";

    private static final String DEFAULT_GOOGLE_CLIENT_SECRET =
            "CHANGE_ME";

    public static final String GOOGLE_CLIENT_ID =
            resolveSetting("GOOGLE_CLIENT_ID", DEFAULT_GOOGLE_CLIENT_ID);

    public static final String GOOGLE_CLIENT_SECRET =
            resolveSetting("GOOGLE_CLIENT_SECRET", DEFAULT_GOOGLE_CLIENT_SECRET);

    public static final String GOOGLE_LINK_GET_TOKEN =
            "https://oauth2.googleapis.com/token";

    public static final String GOOGLE_LINK_GET_USER_INFO =
            "https://www.googleapis.com/oauth2/v2/userinfo?access_token=";

        public static String buildRedirectUri(HttpServletRequest request) {
                return request.getScheme() + "://" + request.getServerName()
                                + ":" + request.getServerPort() + request.getContextPath() + "/login-google";
        }

        public static String buildGoogleAuthUrl(HttpServletRequest request, String state) {
                String redirectUri = buildRedirectUri(request);
                return "https://accounts.google.com/o/oauth2/auth"
                                + "?client_id=" + URLEncoder.encode(GOOGLE_CLIENT_ID, StandardCharsets.UTF_8)
                                + "&redirect_uri=" + URLEncoder.encode(redirectUri, StandardCharsets.UTF_8)
                                + "&response_type=code"
                                + "&scope=" + URLEncoder.encode("email profile", StandardCharsets.UTF_8)
                                + "&state=" + URLEncoder.encode(state == null ? "" : state, StandardCharsets.UTF_8);
        }

        private static String resolveSetting(String key, String fallback) {
                String value = System.getenv(key);
                if (value == null || value.isBlank()) {
                        value = System.getProperty(key);
                }
                if (value == null || value.isBlank()) {
                        return fallback;
                }
                return value.trim();
        }
}