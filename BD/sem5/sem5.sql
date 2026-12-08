USE parcDistractii;
GO

CREATE INDEX IX_ATRACTII_nume_asc_filtered ON Atractii
(nume ASC) WHERE nume > 'C';
GO 

SELECT nume, descriere FROM Atractii WHERE nume > 'C';
SELECT nume, descriere FROM Atractii WHERE nume > 'C';

ALTER INDEX IX_ATRACTII_nume_asc_filtered ON Atractii DISABLE;
