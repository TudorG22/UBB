USE BDBisnitar;
GO

-- Fiecare modificare primeste automat un numar si retine comanda inversa.
IF OBJECT_ID('IstoricModificari') IS NULL
    CREATE TABLE IstoricModificari
    (
        numar INT PRIMARY KEY IDENTITY(1,1),
        comanda VARCHAR(MAX) NOT NULL,
        inversa VARCHAR(MAX) NOT NULL,
        versiuneaCurenta INT
    );
GO

SELECT * FROM IstoricModificari;
GO;

-- Executa modificarea si o salveaza numai daca a reusit.
CREATE OR ALTER PROCEDURE AplicaModificare
    @comanda VARCHAR(MAX), @inversa VARCHAR(MAX)
AS
BEGIN
    SET XACT_ABORT ON;
    BEGIN TRY
        BEGIN TRANSACTION;
        EXEC (@comanda);
        INSERT INTO IstoricModificari(comanda, inversa) VALUES (@comanda, @inversa);
        UPDATE IstoricModificari SET IstoricModificari.versiuneaCurenta = IstoricModificari.versiuneaCurenta + 1;
        COMMIT TRANSACTION;
    END TRY
    BEGIN CATCH
        IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;
        THROW;
    END CATCH;
END;
GO

-- 1. Modifica tipul coloanei VIN.
CREATE OR ALTER PROCEDURE VinVarchar
AS
BEGIN
    -- Nu salvam un pas daca tipul este deja VARCHAR.
    IF EXISTS (SELECT * FROM INFORMATION_SCHEMA.COLUMNS
               WHERE TABLE_SCHEMA = 'dbo' AND TABLE_NAME = 'Bolizi'
               AND COLUMN_NAME = 'VIN' AND DATA_TYPE = 'varchar')
        RETURN;
    EXEC AplicaModificare
        'ALTER TABLE Bolizi ALTER COLUMN VIN VARCHAR(17) NULL',
        'ALTER TABLE Bolizi ALTER COLUMN VIN CHAR(17) NULL';
END;
GO

CREATE OR ALTER PROCEDURE VinChar
AS
BEGIN
    IF EXISTS (SELECT * FROM INFORMATION_SCHEMA.COLUMNS
               WHERE TABLE_SCHEMA = 'dbo' AND TABLE_NAME = 'Bolizi'
               AND COLUMN_NAME = 'VIN' AND DATA_TYPE = 'char')
        RETURN;
    EXEC AplicaModificare
        'ALTER TABLE Bolizi ALTER COLUMN VIN CHAR(17) NULL',
        'ALTER TABLE Bolizi ALTER COLUMN VIN VARCHAR(17) NULL';
END;
GO

-- 2. Adauga/sterge valoarea implicita.
CREATE OR ALTER PROCEDURE AdaugaDefault
AS
BEGIN
    EXEC AplicaModificare
        'ALTER TABLE Bolizi ADD CONSTRAINT DF_Bolizi_Kilometraj DEFAULT 0 FOR kilometraj',
        'ALTER TABLE Bolizi DROP CONSTRAINT DF_Bolizi_Kilometraj';
END;
GO

CREATE OR ALTER PROCEDURE StergeDefault
AS
BEGIN
    EXEC AplicaModificare
        'ALTER TABLE Bolizi DROP CONSTRAINT DF_Bolizi_Kilometraj',
        'ALTER TABLE Bolizi ADD CONSTRAINT DF_Bolizi_Kilometraj DEFAULT 0 FOR kilometraj';
END;
GO

-- 3. Creeaza/sterge tabela Revizii.
CREATE OR ALTER PROCEDURE CreeazaRevizii
AS
BEGIN
    EXEC AplicaModificare
        'CREATE TABLE Revizii (id_revizie INT PRIMARY KEY IDENTITY(1,1), id_bolid INT)',
        'DROP TABLE Revizii';
END;
GO

CREATE OR ALTER PROCEDURE StergeRevizii
AS
BEGIN
    -- Retinem si campul/cheia adaugate prin procedurile de mai jos.
    DECLARE @inversa VARCHAR(MAX);
    SET @inversa = 'CREATE TABLE Revizii (id_revizie INT PRIMARY KEY IDENTITY(1,1), id_bolid INT);';
    IF COL_LENGTH('Revizii', 'data_revizie') IS NOT NULL
        SET @inversa = @inversa + 'ALTER TABLE Revizii ADD data_revizie DATE;';
    IF OBJECT_ID('FK_Revizii_Bolizi', 'F') IS NOT NULL
        SET @inversa = @inversa + 'ALTER TABLE Revizii ADD CONSTRAINT FK_Revizii_Bolizi FOREIGN KEY (id_bolid) REFERENCES Bolizi(id_bolid);';
    EXEC AplicaModificare 'DROP TABLE Revizii', @inversa;
END;
GO

-- 4. Adauga/sterge campul data_revizie.
CREATE OR ALTER PROCEDURE AdaugaDataRevizie
AS
BEGIN
    EXEC AplicaModificare
        'ALTER TABLE Revizii ADD data_revizie DATE',
        'ALTER TABLE Revizii DROP COLUMN data_revizie';
END;
GO

CREATE OR ALTER PROCEDURE StergeDataRevizie
AS
BEGIN
    EXEC AplicaModificare
        'ALTER TABLE Revizii DROP COLUMN data_revizie',
        'ALTER TABLE Revizii ADD data_revizie DATE';
END;
GO

-- 5. Adauga/sterge cheia straina.
CREATE OR ALTER PROCEDURE AdaugaCheieStraina
AS
BEGIN
    EXEC AplicaModificare
        'ALTER TABLE Revizii ADD CONSTRAINT FK_Revizii_Bolizi FOREIGN KEY (id_bolid) REFERENCES Bolizi(id_bolid)',
        'ALTER TABLE Revizii DROP CONSTRAINT FK_Revizii_Bolizi';
END;
GO

CREATE OR ALTER PROCEDURE StergeCheieStraina
AS
BEGIN
    EXEC AplicaModificare
        'ALTER TABLE Revizii DROP CONSTRAINT FK_Revizii_Bolizi',
        'ALTER TABLE Revizii ADD CONSTRAINT FK_Revizii_Bolizi FOREIGN KEY (id_bolid) REFERENCES Bolizi(id_bolid)';
END;
GO

-- Undo: anuleaza ultimele @pasi modificari, in ordine inversa.
CREATE OR ALTER PROCEDURE SchimbaVersiunea @versiunea INT
AS
BEGIN
    DECLARE @pasi INT;
    SET @pasi = @versiuneaCurenta - @versiunea;

    IF @pasi IS NULL OR @pasi < 0 OR @pasi > (SELECT COUNT(*) FROM IstoricModificari)
    BEGIN
        RAISERROR('Numar de versiune invalid.', 16, 1);
        RETURN;
    END;

    DECLARE @numar INT, @inversa VARCHAR(MAX);
    SET XACT_ABORT ON;
    BEGIN TRY
        BEGIN TRANSACTION;
        WHILE @pasi > 0
        BEGIN
            SELECT TOP 1 @numar = numar, @inversa = inversa
            FROM IstoricModificari ORDER BY numar DESC;
            EXEC (@inversa);
            DELETE FROM IstoricModificari WHERE numar = @numar;
            UPDATE IstoricModificari SET IstoricModificari.versiuneaCurenta = @versiunea;
        END;
        COMMIT TRANSACTION;
    END TRY
    BEGIN CATCH
        IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;
        THROW;
    END CATCH;
END;
GO


EXEC AplicaModificare @comanda=VinVarchar, @inversa=VinChar
EXEC SchimbaVersiunea @pasi=5