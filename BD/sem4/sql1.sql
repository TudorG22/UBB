USE parcDistractii;
GO  

CREATE FUNCTION dbo.ReturneazaNoteAtractii(@varsta_min INT)
RETURNS TABLE AS
RETURN
    SELECT A.nume, AV.nota, V.email
    FROM atractii A
    INNER JOIN atractiiVizitate AV ON A.id_atractie = AV.id_atractie
    INNER JOIN vizitatori V ON AV.id_vizitator = V.id_vizitator
    WHERE A.varsta_minima_recomandata = @varsta_min;
GO

--Apelul functiei

SELECT * FROM dbo.ReturneazaNoteAtractii(12);