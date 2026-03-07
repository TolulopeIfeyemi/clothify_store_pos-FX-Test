package utill;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

public final class ItemImageStorageUtil {
    private static final int MAX_IMAGES = 5;

    private ItemImageStorageUtil() {
    }

    public static List<String> replaceImages(String itemCode, List<File> imageFiles, List<String> existingImageUris) throws IOException {
        if (imageFiles == null || imageFiles.isEmpty()) {
            return sanitizeUris(existingImageUris);
        }

        List<File> limitedFiles = imageFiles.size() > MAX_IMAGES ? imageFiles.subList(0, MAX_IMAGES) : imageFiles;
        Path itemDirectory = AppConfig.getItemImageDirectory().resolve(sanitizeDirectoryName(itemCode));
        deleteDirectoryIfExists(itemDirectory);
        Files.createDirectories(itemDirectory);

        List<String> savedUris = new ArrayList<>();
        for (int i = 0; i < limitedFiles.size(); i++) {
            File imageFile = limitedFiles.get(i);
            String extension = getExtension(imageFile.getName());
            String fileName = String.format(Locale.ROOT, "%s-%d%s", sanitizeDirectoryName(itemCode), i + 1, extension);
            Path destination = itemDirectory.resolve(fileName);
            Files.copy(imageFile.toPath(), destination, StandardCopyOption.REPLACE_EXISTING);
            savedUris.add(destination.toUri().toString());
        }
        return savedUris;
    }

    public static void deleteItemImages(String itemCode) throws IOException {
        deleteDirectoryIfExists(AppConfig.getItemImageDirectory().resolve(sanitizeDirectoryName(itemCode)));
    }

    public static List<String> sanitizeUris(List<String> imageUris) {
        List<String> sanitized = new ArrayList<>();
        if (imageUris == null) {
            return sanitized;
        }

        for (String imageUri : imageUris) {
            if (imageUri != null && !imageUri.trim().isEmpty()) {
                sanitized.add(imageUri.trim());
            }
            if (sanitized.size() == MAX_IMAGES) {
                break;
            }
        }
        return sanitized;
    }

    private static void deleteDirectoryIfExists(Path directory) throws IOException {
        if (!Files.exists(directory)) {
            return;
        }
        try (Stream<Path> pathStream = Files.walk(directory)) {
            pathStream.sorted(Comparator.reverseOrder())
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException exception) {
                            throw new IllegalStateException("Failed to delete stored item image path: " + path, exception);
                        }
                    });
        }
    }

    private static String sanitizeDirectoryName(String itemCode) {
        String base = itemCode == null || itemCode.isBlank() ? "item" : itemCode.trim();
        return base.replaceAll("[^a-zA-Z0-9-_]", "_");
    }

    private static String getExtension(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');
        return dotIndex >= 0 ? fileName.substring(dotIndex) : ".img";
    }
}
