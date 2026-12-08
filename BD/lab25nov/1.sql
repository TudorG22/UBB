USE BDBisnitar;
GO

-- index nonclustered simplu
-- SELECT

CREATE NONCLUSTERED INDEX IX_nume_clienti
ON Clienti(nume);
GO

-- index nonclustered multicoloana
CREATE NONCLUSTERED INDEX IX_nume_telefon_clienti
ON Clienti(nume, telefon);
GO

-- index clustered ### no se puedes

--CREATE CLUSTERED INDEX IX_id_clienti
--ON Clienti(id_client);
--GO

-- 5000 clienti cu nume aleatoare
INSERT INTO Clienti (nume, email)
SELECT TOP (5000)
    CHOOSE(1 + (CHECKSUM(NEWID()) & 2147483647) % 5,
        'Ana', 'Maria', 'Andrei', 'Vlad', 'Ioana') + ' ' +
    CHOOSE(1 + (CHECKSUM(NEWID()) & 2147483647) % 5,
        'Pop', 'Ionescu', 'Rusu', 'Marin', 'Dumitru'),
    'lab25nov_test@example.invalid'
FROM sys.all_objects a CROSS JOIN sys.all_objects b;
GO

-- DELETE FROM Clienti WHERE email = 'lab25nov_test@example.invalid';

SELECT nume FROM Clienti WHERE Clienti.nume = 'Ioana Ionescu'
