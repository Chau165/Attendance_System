IF COL_LENGTH('EmployeeFaceProfiles', 'FaceEmbedding') IS NULL
BEGIN
    ALTER TABLE EmployeeFaceProfiles
    ADD FaceEmbedding NVARCHAR(MAX) NULL;
END;

IF COL_LENGTH('EmployeeFaceProfiles', 'FaceModel') IS NULL
BEGIN
    ALTER TABLE EmployeeFaceProfiles
    ADD FaceModel NVARCHAR(100) NULL;
END;

IF COL_LENGTH('EmployeeFaceProfiles', 'EmbeddingDimension') IS NULL
BEGIN
    ALTER TABLE EmployeeFaceProfiles
    ADD EmbeddingDimension INT NULL;
END;
