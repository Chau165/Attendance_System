package com.example.attendancesystem.service;

import com.example.attendancesystem.config.FaceRecognitionProperties;
import com.example.attendancesystem.dto.response.EmployeeFaceProfileResponse;
import com.example.attendancesystem.dto.response.FaceEmbeddingResponse;
import com.example.attendancesystem.entity.EmployeeFaceProfiles;
import com.example.attendancesystem.entity.Employees;
import com.example.attendancesystem.exception.BadRequestException;
import com.example.attendancesystem.exception.FaceRecognitionException;
import com.example.attendancesystem.exception.ResourceNotFoundException;
import com.example.attendancesystem.repository.EmployeeFaceProfilesRepository;
import com.example.attendancesystem.repository.EmployeesRepository;
import jakarta.transaction.Transactional;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class EmployeeFaceProfileService {

    private final EmployeesRepository employeesRepository;
    private final EmployeeFaceProfilesRepository faceProfilesRepository;
    private final FaceRecognitionClient faceRecognitionClient;
    private final QdrantFaceVectorService qdrantFaceVectorService;
    private final FaceRecognitionProperties properties;

    public EmployeeFaceProfileService(EmployeesRepository employeesRepository,
            EmployeeFaceProfilesRepository faceProfilesRepository,
            FaceRecognitionClient faceRecognitionClient,
            QdrantFaceVectorService qdrantFaceVectorService,
            FaceRecognitionProperties properties) {
        this.employeesRepository = employeesRepository;
        this.faceProfilesRepository = faceProfilesRepository;
        this.faceRecognitionClient = faceRecognitionClient;
        this.qdrantFaceVectorService = qdrantFaceVectorService;
        this.properties = properties;
    }

    @Transactional
    public EmployeeFaceProfileResponse createFaceProfile(Integer employeeId, MultipartFile file) {
        Employees employee = employeesRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay nhan vien id=" + employeeId));

        FaceEmbeddingResponse embedding = faceRecognitionClient.createEmbedding(file);
        String imagePath = saveFaceImage(employeeId, file);

        EmployeeFaceProfiles profile = new EmployeeFaceProfiles();
        profile.setEmployees(employee);
        profile.setVectorId(UUID.randomUUID().toString());
        profile.setVectorCollectionName(properties.getVectorCollectionName());
        profile.setFaceImagePath(imagePath);
        profile.setFaceEmbedding(faceRecognitionClient.embeddingToJson(embedding));
        profile.setFaceModel(embedding.getModel());
        profile.setEmbeddingDimension(resolveDimension(embedding));
        profile.setIsActive(true);
        profile.setCreatedAt(new Date());

        EmployeeFaceProfiles savedProfile = faceProfilesRepository.save(profile);
        qdrantFaceVectorService.upsertFaceProfile(savedProfile, embedding.getEmbedding());
        return toResponse(savedProfile);
    }

    private Integer resolveDimension(FaceEmbeddingResponse embedding) {
        if (embedding.getDimension() != null) {
            return embedding.getDimension();
        }
        return embedding.getEmbedding() == null ? null : embedding.getEmbedding().size();
    }

    private String saveFaceImage(Integer employeeId, MultipartFile file) {
        try {
            Path storageRoot = Paths.get(properties.getImageStoragePath()).toAbsolutePath().normalize();
            Files.createDirectories(storageRoot);

            String fileName = employeeId + "_" + UUID.randomUUID() + extensionOf(file);
            Path targetPath = storageRoot.resolve(fileName).normalize();
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            return properties.getImageStoragePath().replace("\\", "/") + "/" + fileName;
        } catch (IOException exception) {
            throw new FaceRecognitionException("Khong luu duoc anh khuon mat", exception);
        }
    }

    private String extensionOf(MultipartFile file) {
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isBlank()) {
            return ".jpg";
        }

        String fileName = Paths.get(originalFilename).getFileName().toString();
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
            return ".jpg";
        }

        String extension = fileName.substring(dotIndex).toLowerCase(Locale.ROOT);
        if (!extension.matches("\\.(jpg|jpeg|png|webp|bmp)")) {
            throw new BadRequestException("Dinh dang anh chi ho tro jpg, jpeg, png, webp, bmp");
        }
        return extension;
    }

    private EmployeeFaceProfileResponse toResponse(EmployeeFaceProfiles profile) {
        return new EmployeeFaceProfileResponse(
                profile.getFaceProfileId(),
                profile.getEmployees().getEmployeeId(),
                profile.getVectorId(),
                profile.getVectorCollectionName(),
                profile.getFaceImagePath(),
                profile.getFaceModel(),
                profile.getEmbeddingDimension(),
                profile.getIsActive(),
                profile.getCreatedAt()
        );
    }
}
