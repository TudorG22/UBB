USE BDBisnitar;
GO

-- Relatia M:N: Bolizi - BoliziDotari - Dotari.
-- GO separa blocurile. @ marcheaza un parametru sau o variabila.

-- 1. Functii: verificare si formatare.
CREATE OR ALTER FUNCTION dbo.ValideazaBolid
(@an SMALLINT, @km INT, @VIN VARCHAR(17))
RETURNS BIT
AS
BEGIN
    IF @an BETWEEN 1886 AND YEAR(GETDATE()) + 1
       AND @km >= 0 AND LEN(@VIN) = 17
        RETURN 1;
    RETURN 0;
END;
GO

CREATE OR ALTER FUNCTION dbo.FormateazaNumeDotare(@nume VARCHAR(100))
RETURNS VARCHAR(100)
AS
BEGIN
    -- Elimina spatiile de la inceput si sfarsit.
    RETURN LTRIM(RTRIM(@nume));
END;
GO

-- 2. Initializare: aceste constrangeri, tabele si indecsi se creeaza o singura data.
-- CHECK respinge datele invalide, inclusiv la INSERT/UPDATE direct.
ALTER TABLE Bolizi ADD CONSTRAINT CK_Bolizi_Date CHECK
(id_model IS NOT NULL AND dbo.ValideazaBolid(an_fabricatie, kilometraj, VIN) = 1);

ALTER TABLE Dotari ADD CONSTRAINT CK_Dotari_Nume CHECK
(nume IS NOT NULL AND LEN(LTRIM(RTRIM(nume))) > 0);
-- BoliziDotari are deja cheie primara compusa si doua chei straine.

CREATE TABLE LogBolizi
(
    id_log INT PRIMARY KEY IDENTITY(1,1),
    id_bolid INT,
    id_model INT,
    an_fabricatie SMALLINT,
    kilometraj INT,
    VIN VARCHAR(17),
    operatie VARCHAR(6),
    data_operatie DATETIME,
    login_sql VARCHAR(128)
);

CREATE TABLE LogDotari
(
    id_log INT PRIMARY KEY IDENTITY(1,1),
    id_dotare INT,
    nume VARCHAR(100),
    operatie VARCHAR(6),
    data_operatie DATETIME,
    login_sql VARCHAR(128)
);

CREATE TABLE LogBoliziDotari
(
    id_log INT PRIMARY KEY IDENTITY(1,1),
    id_bolid INT,
    id_dotare INT,
    operatie VARCHAR(6),
    data_operatie DATETIME,
    login_sql VARCHAR(128)
);

CREATE NONCLUSTERED INDEX IX_Bolizi_AnFabricatie ON Bolizi(an_fabricatie);
CREATE NONCLUSTERED INDEX IX_Dotari_Nume ON Dotari(nume);
CREATE NONCLUSTERED INDEX IX_BoliziDotari_DotareBolid ON BoliziDotari(id_dotare, id_bolid);
GO

-- 3. CRUD: INSERT, SELECT, UPDATE, DELETE.
-- OUTPUT trimite inapoi ID-ul nou; SCOPE_IDENTITY() il obtine dupa INSERT.
CREATE OR ALTER PROCEDURE AdaugaBolid
    @id_model INT, @an_fabricatie SMALLINT, @kilometraj INT,
    @VIN VARCHAR(17), @id_bolid INT OUTPUT
AS
BEGIN
    INSERT INTO Bolizi(id_model, an_fabricatie, kilometraj, VIN)
    VALUES (@id_model, @an_fabricatie, @kilometraj, @VIN);
    SET @id_bolid = SCOPE_IDENTITY();
END;
GO

CREATE OR ALTER PROCEDURE CitesteBolizi
AS
BEGIN
    SELECT * FROM Bolizi;
END;
GO

CREATE OR ALTER PROCEDURE ModificaBolid
    @id_bolid INT, @id_model INT, @an_fabricatie SMALLINT,
    @kilometraj INT, @VIN VARCHAR(17)
AS
BEGIN
    UPDATE Bolizi
    SET id_model = @id_model, an_fabricatie = @an_fabricatie,
        kilometraj = @kilometraj, VIN = @VIN
    WHERE id_bolid = @id_bolid;
END;
GO

CREATE OR ALTER PROCEDURE StergeBolid @id_bolid INT
AS
BEGIN
    -- Cheile straine blocheaza stergerea daca bolidul mai este referit.
    DELETE FROM Bolizi WHERE id_bolid = @id_bolid;
END;
GO

CREATE OR ALTER PROCEDURE AdaugaDotare @nume VARCHAR(100), @id_dotare INT OUTPUT
AS
BEGIN
    INSERT INTO Dotari(nume) VALUES (dbo.FormateazaNumeDotare(@nume));
    SET @id_dotare = SCOPE_IDENTITY();
END;
GO

CREATE OR ALTER PROCEDURE CitesteDotari
AS
BEGIN
    SELECT * FROM Dotari;
END;
GO

CREATE OR ALTER PROCEDURE ModificaDotare @id_dotare INT, @nume VARCHAR(100)
AS
BEGIN
    UPDATE Dotari SET nume = dbo.FormateazaNumeDotare(@nume)
    WHERE id_dotare = @id_dotare;
END;
GO

CREATE OR ALTER PROCEDURE StergeDotare @id_dotare INT
AS
BEGIN
    -- Se sterg mai intai asocierile din BoliziDotari.
    DELETE FROM Dotari WHERE id_dotare = @id_dotare;
END;
GO

CREATE OR ALTER PROCEDURE AdaugaBolidDotare @id_bolid INT, @id_dotare INT
AS
BEGIN
    INSERT INTO BoliziDotari(id_bolid, id_dotare) VALUES (@id_bolid, @id_dotare);
END;
GO

CREATE OR ALTER PROCEDURE CitesteBoliziDotari
AS
BEGIN
    SELECT * FROM BoliziDotari;
END;
GO

CREATE OR ALTER PROCEDURE ModificaBolidDotare
    @id_bolid INT, @id_dotare INT, @id_bolid_nou INT, @id_dotare_nou INT
AS
BEGIN
    UPDATE BoliziDotari SET id_bolid = @id_bolid_nou, id_dotare = @id_dotare_nou
    WHERE id_bolid = @id_bolid AND id_dotare = @id_dotare;
END;
GO

CREATE OR ALTER PROCEDURE StergeBolidDotare @id_bolid INT, @id_dotare INT
AS
BEGIN
    DELETE FROM BoliziDotari WHERE id_bolid = @id_bolid AND id_dotare = @id_dotare;
END;
GO

-- 4. Triggere: ruleaza automat dupa UPDATE sau DELETE.
-- deleted = randurile vechi; inserted = randurile noi (doar la UPDATE aici).
-- Salvam toate randurile vechi, tipul operatiei, data si login-ul SQL.
CREATE OR ALTER TRIGGER TR_Bolizi_Log ON Bolizi AFTER UPDATE, DELETE
AS
BEGIN
    SET NOCOUNT ON; -- Ascunde numarul de randuri inserate in log.
    DECLARE @op VARCHAR(6);
    IF EXISTS (SELECT * FROM inserted)
        SET @op = 'UPDATE';
    ELSE
        SET @op = 'DELETE';

    INSERT INTO LogBolizi
        (id_bolid, id_model, an_fabricatie, kilometraj, VIN, operatie, data_operatie, login_sql)
    SELECT id_bolid, id_model, an_fabricatie, kilometraj, VIN, @op, GETDATE(), SUSER_SNAME()
    FROM deleted;
END;
GO

CREATE OR ALTER TRIGGER TR_Dotari_Log ON Dotari AFTER UPDATE, DELETE
AS
BEGIN
    SET NOCOUNT ON;
    DECLARE @op VARCHAR(6);
    IF EXISTS (SELECT * FROM inserted)
        SET @op = 'UPDATE';
    ELSE
        SET @op = 'DELETE';

    INSERT INTO LogDotari(id_dotare, nume, operatie, data_operatie, login_sql)
    SELECT id_dotare, nume, @op, GETDATE(), SUSER_SNAME() FROM deleted;
END;
GO

CREATE OR ALTER TRIGGER TR_BoliziDotari_Log ON BoliziDotari AFTER UPDATE, DELETE
AS
BEGIN
    SET NOCOUNT ON;
    DECLARE @op VARCHAR(6);
    IF EXISTS (SELECT * FROM inserted)
        SET @op = 'UPDATE';
    ELSE
        SET @op = 'DELETE';

    INSERT INTO LogBoliziDotari(id_bolid, id_dotare, operatie, data_operatie, login_sql)
    SELECT id_bolid, id_dotare, @op, GETDATE(), SUSER_SNAME() FROM deleted;
END;
GO

-- 5. View = o interogare salvata.
CREATE OR ALTER VIEW vw_BoliziDotari
AS
    SELECT B.id_bolid, B.VIN, B.an_fabricatie, D.id_dotare, D.nume
    FROM Bolizi B
    JOIN BoliziDotari BD ON B.id_bolid = BD.id_bolid
    JOIN Dotari D ON BD.id_dotare = D.id_dotare;
GO

CREATE OR ALTER VIEW vw_NumarBoliziPeDotare
AS
    SELECT D.id_dotare, D.nume, COUNT(BD.id_bolid) AS numar_bolizi
    FROM Dotari D
    LEFT JOIN BoliziDotari BD ON D.id_dotare = BD.id_dotare
    GROUP BY D.id_dotare, D.nume;
GO

