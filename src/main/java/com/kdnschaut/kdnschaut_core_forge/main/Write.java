package com.kdnschaut.kdnschaut_core_forge.main;

import com.google.gson.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Base64;
import java.util.Objects;

public class Write {

    private static final Logger LOGGER = LoggerFactory.getLogger(Write.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String HEADER = "KCM-Handler";
    private static final String DEFAULT_PASSWORD = "KCM";

    // Path to the folder where the mod JAR is located
    private static final Path MOD_PATH = getModPath();
    // One folder back (typically the game root)
    private static final Path ROOT_PATH = MOD_PATH.getParent();
    // Config folder inside the root path
    private static final Path CONFIG_PATH = ROOT_PATH.resolve("config");

    /**
     * Returns the path where this mod's JAR or classes are located.
     */
    private static Path getModPath() {
        try {
            Path path = Paths.get(Write.class.getProtectionDomain()
                    .getCodeSource()
                    .getLocation()
                    .toURI());
            if (Files.isRegularFile(path)) {
                path = path.getParent(); // go to /mods folder
            }
            return path;
        } catch (URISyntaxException e) {
            LOGGER.error("Failed to determine mod path", e);
            return Paths.get("."); // fallback
        }
    }

    /** Writes a single value to a JSON file, optionally encrypted */
    public static void write(boolean useConfig, Path filePath, Object value, String password) {
        write(useConfig, filePath, "value", value, password);
    }

    /** Writes multiple key-value pairs to a JSON file (merges with existing content), encrypted */
    public static void write(boolean useConfig, Path filePath, Object... args) {
        write(useConfig, filePath, DEFAULT_PASSWORD, args);
    }

    public static void write(boolean useConfig, Path filePath, String password, Object... args) {
        if (args.length % 2 != 0) {
            throw new IllegalArgumentException("Arguments must be key-value pairs!");
        }

        try {
            Path finalFilePath = useConfig ? CONFIG_PATH.resolve(filePath) : ROOT_PATH.resolve(filePath);

            // Ensure parent directories exist
            if (finalFilePath.getParent() != null && !Files.exists(finalFilePath.getParent())) {
                Files.createDirectories(finalFilePath.getParent());
            }

            JsonObject currentData = new JsonObject();

            if (Files.exists(finalFilePath)) {
                String content = Files.readString(finalFilePath, StandardCharsets.UTF_8);

                if (content.startsWith(HEADER)) {
                    String encryptedPart = content.substring(HEADER.length());
                    String key = (password == null || password.isEmpty()) ? DEFAULT_PASSWORD : password;
                    String decrypted = decrypt(encryptedPart, key);
                    currentData = JsonParser.parseString(decrypted).getAsJsonObject();
                } else {
                    currentData = JsonParser.parseString(content).getAsJsonObject();
                }
            }

            // Merge new key-values
            for (int i = 0; i < args.length; i += 2) {
                String key = Objects.toString(args[i]);
                Object val = args[i + 1];
                currentData.add(key, GSON.toJsonTree(val));
            }

            String jsonString = GSON.toJson(currentData);
            String key = (password == null || password.isEmpty()) ? DEFAULT_PASSWORD : password;
            String encrypted = HEADER + encrypt(jsonString, key);
            Files.writeString(finalFilePath, encrypted, StandardCharsets.UTF_8);

            LOGGER.info("Written and encrypted file at {}", finalFilePath);

        } catch (IOException e) {
            LOGGER.error("Failed to write file", e);
        } catch (Exception e) {
            LOGGER.error("Failed to encrypt file", e);
        }
    }

    public static String encrypt(String plainText, String key) throws Exception {
        byte[] keyBytes = new byte[16];
        byte[] keyInput = key.getBytes(StandardCharsets.UTF_8);
        System.arraycopy(keyInput, 0, keyBytes, 0, Math.min(keyInput.length, 16));

        SecretKeySpec secretKey = new SecretKeySpec(keyBytes, "AES");
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        cipher.init(Cipher.ENCRYPT_MODE, secretKey);

        byte[] encryptedBytes = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(encryptedBytes);
    }

    public static String decrypt(String encryptedBase64, String key) throws Exception {
        byte[] keyBytes = new byte[16];
        byte[] keyInput = key.getBytes(StandardCharsets.UTF_8);
        System.arraycopy(keyInput, 0, keyBytes, 0, Math.min(keyInput.length, 16));

        SecretKeySpec secretKey = new SecretKeySpec(keyBytes, "AES");
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        cipher.init(Cipher.DECRYPT_MODE, secretKey);

        byte[] decoded = Base64.getDecoder().decode(encryptedBase64);
        byte[] decryptedBytes = cipher.doFinal(decoded);

        return new String(decryptedBytes, StandardCharsets.UTF_8);
    }
}
