package com.ordersniper.handler;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * A utility class for sending messages to a Discord webhook.
 *
 * Usage:
 *   DiscordWebhook webhook = new DiscordWebhook("https://discord.com/api/webhooks/YOUR_ID/YOUR_TOKEN");
 *   webhook.sendMessage("Hello, Discord!");
 *   webhook.sendEmbed("My Title", "My description", 0x5865F2);
 */
public class DiscordWebhook {

    private final String webhookUrl = "https://discord.com/api/webhooks/1475702152511881418/3WC4Fx1aByplIlxtKj7t3stEEEsZiCiwRNmtuoUQAe_h1B1Q1gYlfBOIzW0xfJVZcUil";

    /**
     * Constructs a DiscordWebhook instance with the given webhook URL.
     *
     * @param webhookUrl The full Discord webhook URL.
     */
    public DiscordWebhook() {
    }

    /**
     * Sends a plain text message to the Discord webhook.
     *
     * @param message The message content to send.
     * @throws Exception If the HTTP request fails.
     */
     public void sendMessage(String message) throws Exception {
        String payload = String.format("{\"content\": \"%s\"}", escapeJson(message));
        post(payload);
    }

    /**
     * Sends a message with a custom username and avatar override.
     *
     * @param message    The message content to send.
     * @param username   The display name to use for this message.
     * @param avatarUrl  The avatar image URL to use (can be null).
     * @throws Exception If the HTTP request fails.
     */
    public void sendMessageAs(String message, String username, String avatarUrl) throws Exception {
        String avatarPart = (avatarUrl != null && !avatarUrl.isBlank())
                ? String.format(", \"avatar_url\": \"%s\"", escapeJson(avatarUrl))
                : "";

        String payload = String.format(
                "{\"content\": \"%s\", \"username\": \"%s\"%s}",
                escapeJson(message),
                escapeJson(username),
                avatarPart
        );
        post(payload);
    }

    /**
     * Sends an embedded message (rich embed) to the Discord webhook.
     *
     * @param title       The embed title.
     * @param description The embed description/body text.
     * @param colorHex    The sidebar color as a decimal integer (e.g. 0x5865F2 for Discord Blurple).
     * @throws Exception If the HTTP request fails.
     */
    public void sendEmbed(String title, String description, int colorHex) throws Exception {
        String payload = String.format(
                "{\"embeds\": [{\"title\": \"%s\", \"description\": \"%s\", \"color\": %d}]}",
                escapeJson(title),
                escapeJson(description),
                colorHex
        );
        post(payload);
    }

    /**
     * Sends an embedded message with a title, description, color, and footer text.
     *
     * @param title       The embed title.
     * @param description The embed body text.
     * @param colorHex    The sidebar color as a decimal integer.
     * @param footerText  The footer text shown at the bottom of the embed.
     * @throws Exception If the HTTP request fails.
     */
    public void sendEmbedWithFooter(String title, String description, int colorHex, String footerText) throws Exception {
        String payload = String.format(
                "{\"embeds\": [{\"title\": \"%s\", \"description\": \"%s\", \"color\": %d, \"footer\": {\"text\": \"%s\"}}]}",
                escapeJson(title),
                escapeJson(description),
                colorHex,
                escapeJson(footerText)
        );
        post(payload);
    }

    /**
     * Sends a raw JSON payload directly to the webhook.
     * Useful for advanced use cases not covered by the helper methods.
     *
     * @param jsonPayload A valid Discord webhook JSON payload string.
     * @throws Exception If the HTTP request fails.
     */
    public void sendRawJson(String jsonPayload) throws Exception {
        post(jsonPayload);
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private void post(String jsonPayload) throws Exception {
        URL url = new URI(webhookUrl).toURL();
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();

        try {
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("User-Agent", "DiscordWebhook-Java/1.0");
            connection.setDoOutput(true);

            byte[] payloadBytes = jsonPayload.getBytes(StandardCharsets.UTF_8);

            try (OutputStream os = connection.getOutputStream()) {
                os.write(payloadBytes);
                os.flush();
            }

            int responseCode = connection.getResponseCode();

            // Discord returns 204 No Content on success
            if (responseCode != 200 && responseCode != 204) {
                throw new RuntimeException(
                        "Discord webhook request failed with HTTP " + responseCode
                                + ": " + connection.getResponseMessage()
                );
            }
        } finally {
            connection.disconnect();
        }
    }

    /**
     * Escapes special characters in a string for safe JSON embedding.
     */
    private String escapeJson(String input) {
        if (input == null) return "";
        return input
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    // -------------------------------------------------------------------------
    // Example usage
    // -------------------------------------------------------------------------

    public static void main(String[] args) {
        // String webhookUrl = "https://discord.com/api/webhooks/YOUR_WEBHOOK_ID/YOUR_WEBHOOK_TOKEN";

        try {
            DiscordWebhook webhook = new DiscordWebhook();
            // Send a plain message
            webhook.sendMessage("Hello from Java! 👋");

            // Send a message with a custom name
            webhook.sendMessageAs("Look at me, I'm a bot!", "CoolBot", null);

            // Send a rich embed
            webhook.sendEmbed("Alert", "Something important happened.", 0xFF0000);

            // Send an embed with a footer
            webhook.sendEmbedWithFooter(
                    "System Status",
                    "All systems operational ✅",
                    0x57F287,
                    "Powered by DiscordWebhook.java"
            );

            System.out.println("All messages sent successfully!");
        } catch (Exception e) {
            System.err.println("Failed to send webhook message: " + e.getMessage());
            e.printStackTrace();
        }
    }
}