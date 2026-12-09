USE BDBisnitar;
GO

IF OBJECT_ID('Legaturi_Eliminate' ) IS NULL
    CREATE TABLE Legaturi_Eliminate
    (
        NumeTabelSt VARCHAR(50),
        IdSt INT,
        NumeTabelDr VARCHAR(50),
        IdDr INT
    );
GO

-- 1. transformați o relație 1:N în N:1; Marci -> Modele
BEGIN TRANSACTION;
USE BDBisnitar;

ALTER TABLE Marci ADD id_model INT;
GO

-- Pentru fiecare marca pastram modelul cu ID-ul cel mai mare.
UPDATE Marci
SET id_model = (SELECT MAX(id_model) FROM Modele
                WHERE Modele.id_marca = Marci.id_marca);

INSERT INTO Legaturi_Eliminate (NumeTabelSt, IdSt, NumeTabelDr, IdDr)
SELECT 'Marci', id_marca, 'Modele', id_model
FROM Modele
WHERE id_marca IS NOT NULL
  AND id_model <> (SELECT MAX(m.id_model) FROM Modele m
                   WHERE m.id_marca = Modele.id_marca);

-- Cheia externa initiala are un nume generat automat; il cautam.
DECLARE @fk_modele VARCHAR(128);
SELECT @fk_modele = name FROM sys.foreign_keys
WHERE parent_object_id = OBJECT_ID('Modele')
  AND referenced_object_id = OBJECT_ID('Marci');

EXEC ('ALTER TABLE Modele DROP CONSTRAINT [' + @fk_modele + ']');
ALTER TABLE Modele DROP COLUMN id_marca;

ALTER TABLE Marci ADD CONSTRAINT FK_Marci_Modele
    FOREIGN KEY (id_model) REFERENCES Modele(id_model);

COMMIT; 
GO

-- 2. transformați o relație 1:N în M:N; Samsari -> Achizitii
BEGIN TRANSACTION;
USE BDBisnitar;

CREATE TABLE SamsariAchizitii
(
    id_samsar INT,
    id_achizitie INT,
    PRIMARY KEY (id_samsar, id_achizitie),
    FOREIGN KEY (id_samsar) REFERENCES Samsari(id_samsar),
    FOREIGN KEY (id_achizitie) REFERENCES Achizitii(id_achizitie)
);

-- Mutam toate legaturile existente in tabelul de legatura.
INSERT INTO SamsariAchizitii (id_samsar, id_achizitie)
SELECT id_samsar, id_achizitie FROM Achizitii
WHERE id_samsar IS NOT NULL;

DECLARE @fk_achizitii VARCHAR(128);
SELECT @fk_achizitii = name FROM sys.foreign_keys
WHERE parent_object_id = OBJECT_ID('Achizitii')
  AND referenced_object_id = OBJECT_ID('Samsari');

EXEC ('ALTER TABLE Achizitii DROP CONSTRAINT [' + @fk_achizitii + ']');
ALTER TABLE Achizitii DROP COLUMN id_samsar;


COMMIT; 
GO

-- 3. transformați o relație M:N în 1:N; Bolizi <-> Dotari (prin BoliziDotari)
BEGIN TRANSACTION;
USE BDBisnitar;

ALTER TABLE Dotari ADD id_bolid INT;
GO

-- Pentru fiecare dotare pastram bolidul cu ID-ul cel mai mare.
UPDATE Dotari
SET id_bolid = (SELECT MAX(id_bolid) FROM BoliziDotari
                WHERE BoliziDotari.id_dotare = Dotari.id_dotare);

INSERT INTO Legaturi_Eliminate (NumeTabelSt, IdSt, NumeTabelDr, IdDr)
SELECT 'Bolizi', id_bolid, 'Dotari', id_dotare
FROM BoliziDotari
WHERE id_bolid <> (SELECT MAX(bd.id_bolid) FROM BoliziDotari bd
                   WHERE bd.id_dotare = BoliziDotari.id_dotare);

ALTER TABLE Dotari ADD CONSTRAINT FK_Dotari_Bolizi
    FOREIGN KEY (id_bolid) REFERENCES Bolizi(id_bolid);

DROP TABLE BoliziDotari;


COMMIT; -- Pastreaza transformarea 3.
GO

-- 4. transformați o relație 1:N în 1:1. TipuriInvestitii -> Investitii
BEGIN TRANSACTION;
USE BDBisnitar;

-- Pentru fiecare tip pastram investitia cu ID-ul cel mai mare.
INSERT INTO Legaturi_Eliminate (NumeTabelSt, IdSt, NumeTabelDr, IdDr)
SELECT 'TipuriInvestitii', id_tip_investitie, 'Investitii', id_investitie
FROM Investitii
WHERE id_tip_investitie IS NOT NULL
  AND id_investitie <> (SELECT MAX(i.id_investitie) FROM Investitii i
                        WHERE i.id_tip_investitie = Investitii.id_tip_investitie);

UPDATE Investitii
SET id_tip_investitie = NULL
WHERE id_tip_investitie IS NOT NULL
  AND id_investitie <> (SELECT MAX(i.id_investitie) FROM Investitii i
                        WHERE i.id_tip_investitie = Investitii.id_tip_investitie);

-- Un tip poate aparea o singura data; valorile NULL sunt ignorate.
CREATE UNIQUE INDEX UQ_Investitii_Tip
ON Investitii(id_tip_investitie)
WHERE id_tip_investitie IS NOT NULL;


COMMIT; 
GO

SELECT * FROM Legaturi_Eliminate;