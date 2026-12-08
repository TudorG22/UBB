Lab 7 - Retea de socializare (peste laboratoarele 5 si 6)

PORNIRE
1. PostgreSQL trebuie sa ruleze, cu baza socialnetwork si tabelele users/friendships.
   Pentru o baza noua: psql -U postgres -f database.sql
   database.sql include si friend_requests.sql.
2. Pentru baza existenta din Lab 5/6, ruleaza DOAR friend_requests.sql in pgAdmin
   (Query Tool, baza socialnetwork) sau:
   psql -h localhost -U postgres -d socialnetwork -f friend_requests.sql
3. Verifica db.url, db.user, db.password si page.size in
   src/main/resources/config.properties. GUI-ul necesita repository.type=DATABASE.
4. Din directorul Lab7:
   ./compile
   ./run
   ./runDB ramane o scurtatura pentru modul DATABASE; nu instaleaza PostgreSQL.

Scripturile cauta JDK-ul prin JAVA_HOME, PATH, /usr/lib/jvm, JBR-ul IntelliJ
si ~/.jdks. Gradle 9.1 necesita un JDK 17-25; proiectul se compileaza pentru
Java 21, deci foloseste JDK 21-25. Pe acest calculator este detectat JBR 25.
Poti seta explicit: export JAVA_HOME=/cale/catre/jdk
Prima compilare descarca Gradle, JavaFX si driverul JDBC (necesita internet).
Dependentele si fisierele generate raman in .gradle-user-home, .gradle si build.

UTILIZARE
- Tabelul din stanga: utilizatori paginati; Adauga/Modifica deschid un formular
  separat. ID-ul este generat la adaugare. Stergerea necesita confirmare.
- Randul selectat este utilizatorul curent. Introdu ID-ul destinatarului si
  apasa Trimite cerere. Nu apare nicio prietenie cat timp cererea este PENDING.
- Selecteaza destinatarul (navigand la pagina lui, daca este necesar), apoi
  selecteaza cererea primita si apasa Accepta sau Refuza.
- Acceptarea afiseaza prietenia pentru ambii utilizatori; refuzul pastreaza
  statusul REJECTED fara a crea o prietenie. Istoricul ramane in Cereri primite.
- Tabelele si numarul paginilor se actualizeaza prin Observer. Actualizeaza
  reincarca si modificarile facute din afara aplicatiei.

ALEGERI DE IMPLEMENTARE
- Repository pastreaza contractul din Lab 5: null la save/update reusit,
  entitatea la update pentru un id absent, entitatea stearsa la delete.
- ON DELETE CASCADE este folosit pentru friendships si friend_requests:
  integritatea este garantata de PostgreSQL, inclusiv la stergeri din pgAdmin.
- Service-ul valideaza invitatiile. Indexul unic partial pentru perechea
  neordonata protejeaza si impotriva cererilor PENDING concurente/inverse.
- Raspunsul modifica doar o cerere PENDING a destinatarului. APPROVED si
  inserarea prieteniei sunt salvate in aceeasi tranzactie, cu rollback la eroare.
- Controllerele folosesc numai service-uri; SQL-ul ramane in repository.
- StartApplication construieste service-urile prin factory si le injecteaza
  prin setter. Console.java ramane ca referinta pentru Lab 5/6, fara a fi lansat.
- Implementarile FILE/MEMORY si Template Method din AbstractFileRepository
  sunt pastrate; interfata noua foloseste repository-urile JDBC paginate.

VERIFICARE
Dupa sursarea mediului Java: . ./java-env.sh
Teste de service si FXML fara server: ./gradlew test
Testele JDBC folosesc numai o schema temporara in baza indicata explicit:
  LAB7_TEST_DB_URL=jdbc:postgresql://localhost:5432/socialnetwork \
  LAB7_TEST_DB_USER=postgres LAB7_TEST_DB_PASSWORD=parola ./gradlew test --rerun-tasks
Fara LAB7_TEST_DB_URL, testele PostgreSQL sunt omise. Testele JavaFX ruleaza
headless prin Monocle; aplicatia normala foloseste fereastra desktop.

schimbari.md grupeaza implementarile pentru Lab 5, Lab 6 si Lab 7 A/B(1-5),
cu trimiteri la fisiere si linii din aceasta copie a proiectului.
