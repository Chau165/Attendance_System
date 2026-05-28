package com.example.attendancesystem.service;

import com.example.attendancesystem.entity.EmployeeFaceProfiles;
import com.example.attendancesystem.repository.EmployeeFaceProfilesRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

@Service
public class FaceProfileVectorSyncService {

    private static final Logger LOGGER = LoggerFactory.getLogger(FaceProfileVectorSyncService.class);

    private final EmployeeFaceProfilesRepository faceProfilesRepository;
    private final QdrantFaceVectorService qdrantFaceVectorService;
    private final ObjectMapper objectMapper;

    public FaceProfileVectorSyncService(EmployeeFaceProfilesRepository faceProfilesRepository,
            QdrantFaceVectorService qdrantFaceVectorService,
            ObjectMapper objectMapper) {
        this.faceProfilesRepository = faceProfilesRepository;
        this.qdrantFaceVectorService = qdrantFaceVectorService;
        this.objectMapper = objectMapper;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void syncActiveProfilesToQdrant() {
        List<EmployeeFaceProfiles> profiles = faceProfilesRepository.findByIsActiveTrueAndFaceEmbeddingIsNotNull();
        if (profiles.isEmpty()) {
            return;
        }

        int synced = 0;
        for (EmployeeFaceProfiles profile : profiles) {
            try {
                List<Double> embedding = objectMapper.readValue(
                        profile.getFaceEmbedding(),
                        new TypeReference<List<Double>>() {
                        }
                );
                qdrantFaceVectorService.upsertFaceProfile(profile, embedding);
                synced++;
            } catch (Exception exception) {
                LOGGER.warn("Khong sync duoc face profile {} sang Qdrant: {}",
                        profile.getFaceProfileId(), exception.getMessage());
            }
        }
        LOGGER.info("Da sync {} face profile active sang Qdrant", synced);
    }
}
