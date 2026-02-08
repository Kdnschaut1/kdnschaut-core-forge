package com.kdnschaut.kdnschaut_core_forge.main;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Base64;

public class Read {

    private static final Logger LOGGER = LoggerFactory.getLogger(Read.class);

    private static final String HEADER = "KCM-Handler";
    private static final String DEFAULT_PASSWORD = "KCM";

    // Path to the folder where the mod JAR is located
    private static final Path MOD_PATH = getModPath();
    // One folder back (usually the game root)
    private static final Path ROOT_PATH = MOD_PATH.getParent();
    // Config folder inside the root path
    private static final Path CONFIG_PATH = ROOT_PATH.resolve("config");

    /** Returns the path where this mod's JAR or classes are located */
    private static Path getModPath() {
        try {
            Path path = Paths.get(Read.class.getProtectionDomain()
                    .getCodeSource()
                    .getLocation()
                    .toURI());
            if (Files.isRegularFile(path)) {
                path = path.getParent(); // go to /mods folder if running from JAR
            }
            return path;
        } catch (URISyntaxException e) {
            LOGGER.error("Failed to determine mod path", e);
            return Paths.get("."); // fallback
        }
    }

    /** Reads and decrypts the file content */
    public static String read(boolean useConfig, Path filePath, String password) {
        Path finalFilePath = useConfig ? CONFIG_PATH.resolve(filePath) : ROOT_PATH.resolve(filePath);

        try {
            if (!Files.exists(finalFilePath)) {
                LOGGER.warn("File {} does not exist — skipping read", finalFilePath);
                return "";
            }

            String content = Files.readString(finalFilePath, StandardCharsets.UTF_8);

            if (!content.startsWith(HEADER)) {
                LOGGER.warn("File {} does not have the correct header", finalFilePath);
                return "";
            }

            String encryptedPart = content.substring(HEADER.length());
            String key = (password == null || password.isEmpty()) ? DEFAULT_PASSWORD : password;
            String decrypted = decrypt(encryptedPart, key);

            LOGGER.info("Read and decrypted file at {}", finalFilePath);
            return decrypted;

        } catch (IOException e) {
            LOGGER.error("Failed to read file", e);
            return "";
        } catch (Exception e) {
            LOGGER.error("Failed to decrypt file", e);
            return "";
        }
    }

    /** Convenience method using default password */
    public static String read(boolean useConfig, Path filePath) {
        return read(useConfig, filePath, DEFAULT_PASSWORD);
    }

    /** AES decryption */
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
