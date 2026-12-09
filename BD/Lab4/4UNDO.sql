USE BDBisnitar;
GO

-- 1. Marci -> Modele: N:1 devine din nou 1:N.
BEGIN TRANSACTION;
USE BDBisnitar;

ALTER TABLE Modele ADD id_marca INT;
GO

-- Refacem legaturile pastrate, apoi pe cele eliminate.
UPDATE Modele
SET id_marca = (SELECT id_marca FROM Marci
                WHERE Marci.id_model = Modele.id_model);

UPDATE m
SET id_marca = l.IdSt
FROM Modele m JOIN Legaturi_Eliminate l ON m.id_model = l.IdDr
WHERE l.NumeTabelSt = 'Marci' AND l.NumeTabelDr = 'Modele';

ALTER TABLE Marci DROP CONSTRAINT FK_Marci_Modele;
ALTER TABLE Marci DROP COLUMN id_model;

ALTER TABLE Modele ADD CONSTRAINT FK_Modele_Marci
    FOREIGN KEY (id_marca) REFERENCES Marci(id_marca);

DELETE FROM Legaturi_Eliminate
WHERE NumeTabelSt = 'Marci' AND NumeTabelDr = 'Modele';
COMMIT;
GO

-- 2. Samsari -> Achizitii: M:N devine din nou 1:N.
BEGIN TRANSACTION;
USE BDBisnitar;

ALTER TABLE Achizitii ADD id_samsar INT;
GO

UPDATE Achizitii
SET id_samsar = (SELECT id_samsar FROM SamsariAchizitii
                 WHERE SamsariAchizitii.id_achizitie = Achizitii.id_achizitie);

ALTER TABLE Achizitii ADD CONSTRAINT FK_Achizitii_Samsari
    FOREIGN KEY (id_samsar) REFERENCES Samsari(id_samsar);

DROP TABLE SamsariAchizitii;

COMMIT;
GO

-- 3. Bolizi <-> Dotari: 1:N devine din nou M:N.
BEGIN TRANSACTION;
USE BDBisnitar;

CREATE TABLE BoliziDotari
(
    id_bolid INT,
    id_dotare INT,
    PRIMARY KEY (id_bolid, id_dotare),
    FOREIGN KEY (id_bolid) REFERENCES Bolizi(id_bolid),
    FOREIGN KEY (id_dotare) REFERENCES Dotari(id_dotare)
);

INSERT INTO BoliziDotari (id_bolid, id_dotare)
SELECT id_bolid, id_dotare FROM Dotari
WHERE id_bolid IS NOT NULL;

INSERT INTO BoliziDotari (id_bolid, id_dotare)
SELECT IdSt, IdDr FROM Legaturi_Eliminate
WHERE NumeTabelSt = 'Bolizi' AND NumeTabelDr = 'Dotari';

ALTER TABLE Dotari DROP CONSTRAINT FK_Dotari_Bolizi;
ALTER TABLE Dotari DROP COLUMN id_bolid;

DELETE FROM Legaturi_Eliminate
WHERE NumeTabelSt = 'Bolizi' AND NumeTabelDr = 'Dotari';

COMMIT;
GO

-- 4. TipuriInvestitii -> Investitii: 1:1 devine din nou 1:N.
BEGIN TRANSACTION;
USE BDBisnitar;

DROP INDEX UQ_Investitii_Tip ON Investitii;

UPDATE i
SET id_tip_investitie = l.IdSt
FROM Investitii i JOIN Legaturi_Eliminate l ON i.id_investitie = l.IdDr
WHERE l.NumeTabelSt = 'TipuriInvestitii' AND l.NumeTabelDr = 'Investitii';

DELETE FROM Legaturi_Eliminate
WHERE NumeTabelSt = 'TipuriInvestitii' AND NumeTabelDr = 'Investitii';

COMMIT;
GO
