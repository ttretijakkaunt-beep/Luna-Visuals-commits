package com.angelvisuals.other.customUser;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.angelvisuals.other.customUser.type.RoleType;
import com.angelvisuals.other.customUser.type.SubscriptionType;
import net.minecraft.client.MinecraftClient;

import java.io.File;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Date;

/** Online authorization bridge for the launcher-issued, device-bound session. */
public final class LicenseGate {
    private static final int CONNECT_TIMEOUT_MS = 5_000;
    private static final int READ_TIMEOUT_MS = 7_000;

    private LicenseGate() { }

    public static UserProfile verifyAndCreateProfile() {
        File sessionFile = new File(MinecraftClient.getInstance().runDirectory, "config/angel_visuals/auth-session.json");
        if (!sessionFile.isFile()) {
            // Pre-rebrand launchers wrote the session under the legacy namespace.
            sessionFile = new File(MinecraftClient.getInstance().runDirectory, "config/luna_visuals/auth-session.json");
        }
        if (!sessionFile.isFile()) {
            throw new IllegalStateException("ANGEL VISUALS требует активированный ключ. Запустите игру через лаунчер ANGEL VISUALS Client.");
        }

        try {
            JsonObject session = JsonParser.parseString(Files.readString(sessionFile.toPath(), StandardCharsets.UTF_8)).getAsJsonObject();
            String baseUrl = required(session, "apiBaseUrl");
            String token = required(session, "token");
            String deviceId = required(session, "deviceId");
            URI endpoint = URI.create(baseUrl.replaceAll("/+$", "") + "/v1/verify");
            if (!"https".equalsIgnoreCase(endpoint.getScheme()) || endpoint.getHost() == null) {
                throw new IllegalStateException("Неверный адрес сервиса лицензий.");
            }

            HttpURLConnection connection = (HttpURLConnection) endpoint.toURL().openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            JsonObject request = new JsonObject();
            request.addProperty("token", token);
            request.addProperty("deviceId", deviceId);
            byte[] payload = request.toString().getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(payload.length);
            try (OutputStream output = connection.getOutputStream()) {
                output.write(payload);
            }

            int status = connection.getResponseCode();
            if (status != HttpURLConnection.HTTP_OK) {
                throw new IllegalStateException("Сервис лицензий отклонил доступ (HTTP " + status + "). Откройте лаунчер и активируйте ключ снова.");
            }
            JsonObject response = JsonParser.parseReader(new java.io.InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)).getAsJsonObject();
            if (!response.has("valid") || !response.get("valid").getAsBoolean() || !response.has("profile")) {
                throw new IllegalStateException("Не удалось подтвердить лицензию ANGEL VISUALS.");
            }
            JsonObject profile = response.getAsJsonObject("profile");
            int uid = profile.get("uid").getAsInt();
            String name = profile.get("name").getAsString();
            if (uid <= 0 || !name.matches("[A-Za-z0-9_]{3,16}")) {
                throw new IllegalStateException("Сервис лицензий вернул некорректный профиль.");
            }
            return new UserProfile(uid, name, RoleType.User, new Date(), null, SubscriptionType.ultimate);
        } catch (IllegalStateException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException("Нет связи с сервисом лицензий. Проверьте интернет и повторите запуск через лаунчер.", exception);
        }
    }

    private static String required(JsonObject object, String field) {
        if (!object.has(field) || object.get(field).isJsonNull()) throw new IllegalStateException("В сессии лицензии отсутствует " + field + ".");
        String value = object.get(field).getAsString().trim();
        if (value.isEmpty()) throw new IllegalStateException("В сессии лицензии отсутствует " + field + ".");
        return value;
    }
}
