package pt.psoft.g1.psoftg1.shared.services;

import jakarta.validation.ValidationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import pt.psoft.g1.psoftg1.exceptions.FileStorageException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Optional;
import java.util.UUID;

@Service
public class FileStorageService {

    private final Path fileStorageLocation;
    private final long photoMaxSize;

    public FileStorageService(
            @Value("${file.upload-dir:/tmp/uploads-lms-readers}") String uploadDir,
            @Value("${file.photo_max_size:20000}") long photoMaxSize) {
        this.fileStorageLocation = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.photoMaxSize = photoMaxSize;
        try {
            Files.createDirectories(this.fileStorageLocation);
        } catch (IOException ex) {
            throw new FileStorageException("Could not create upload directory: " + uploadDir, ex);
        }
    }

    public String getRequestPhoto(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getSize() > photoMaxSize) {
            throw new ValidationException("Photo size exceeds maximum allowed size of " + photoMaxSize + " bytes");
        }
        String originalName = file.getOriginalFilename();
        String ext = getExtension(originalName)
                .filter(e -> e.equalsIgnoreCase("png") || e.equalsIgnoreCase("jpg") || e.equalsIgnoreCase("jpeg"))
                .orElseThrow(() -> new ValidationException("Only PNG and JPEG photos are supported"));

        String storedName = UUID.randomUUID() + "." + ext.toLowerCase();
        Path targetLocation = this.fileStorageLocation.resolve(storedName).normalize();
        if (!targetLocation.startsWith(this.fileStorageLocation)) {
            throw new FileStorageException("Invalid file path");
        }
        try {
            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
            return storedName;
        } catch (IOException ex) {
            throw new FileStorageException("Could not store file " + storedName, ex);
        }
    }

    public byte[] getFile(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return null;
        }
        Path path = this.fileStorageLocation.resolve(fileName).normalize();
        if (!path.startsWith(this.fileStorageLocation) || !Files.exists(path)) {
            return null;
        }
        try {
            return Files.readAllBytes(path);
        } catch (IOException ex) {
            throw new FileStorageException("Could not read file " + fileName, ex);
        }
    }

    public void deleteFile(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return;
        }
        Path path = this.fileStorageLocation.resolve(fileName).normalize();
        if (!path.startsWith(this.fileStorageLocation)) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException ex) {
            throw new FileStorageException("Could not delete file " + fileName, ex);
        }
    }

    public Optional<String> getExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return Optional.empty();
        }
        return Optional.of(filename.substring(filename.lastIndexOf('.') + 1));
    }
}
