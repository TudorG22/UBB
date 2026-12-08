# Schimbări în Lab 5, Lab 6 și Lab 7

Schimbări grupate după cerință, cu fișiere și linii.

Toate căile sunt relative la `Lab7`. Pentru fișierele Java, prefixul este
`src/main/java/socialnetwork/`, dacă nu este precizată altă cale.

Lab 5 și Lab 6 descriu baza moștenită din `Lab5-6`. Lab 7 descrie modificările
adăugate în această copie: **A și B(1–5)**.

## Lab 5 — JDBC și persistență

### 1. Baza de date si stergerea in cascada

- [database.sql](database.sql#L1): **1–19**
  Baza socialnetwork, users cu `BIGINT GENERATED ALWAYS AS IDENTITY`, friendships cu `PRIMARY KEY
  (id1, id2)`, `CHECK (id1 < id2)` si chei externe `ON DELETE CASCADE`. Justificarea cascadei este
  in readme.txt.

- [service/UserService.java](src/main/java/socialnetwork/service/UserService.java#L53): **53–67**
  In `DATABASE`, stergerea utilizatorului lasa PostgreSQL sa stearga prieteniile. In `FILE/MEMORY`,
  service-ul sterge explicit prieteniile asociate.

### 2. Repository-uri JDBC si contractul Repository

- [repository/UtilizatorDbRepository.java](src/main/java/socialnetwork/repository/UtilizatorDbRepository.java#L18): **18–124**; [repository/PrietenieDbRepository.java](src/main/java/socialnetwork/repository/PrietenieDbRepository.java#L19): **19–114**
  CRUD cu `DriverManager`, `PreparedStatement` cu parametri ?, `try-with-resources` pentru
  conexiuni, statement-uri si rezultate. Validare inainte de `save/update`; `null` este respins;
  `update` pentru un id absent intoarce entitatea, iar `delete` intoarce entitatea stearsa.
  `SQLException` este impachetat in `RepositoryException`.

- [repository/Repository.java](src/main/java/socialnetwork/repository/Repository.java#L13): **13–50**
  Contractul comun pastrat pentru implementarile `DATABASE`, `FILE` si `MEMORY`.

### 3. ID generat de baza de date

- [repository/UtilizatorDbRepository.java](src/main/java/socialnetwork/repository/UtilizatorDbRepository.java#L32): **32–49**
  `INSERT ... RETURNING id`; ID-ul generat este pus in entitatea `User`.

- [domain/Entity.java](src/main/java/socialnetwork/domain/Entity.java#L19): **19–21**
  `setId` permite atribuirea ID-ului intors de PostgreSQL.

- [validation/UserValidator.java](src/main/java/socialnetwork/validation/UserValidator.java#L13): **13–28**
  In `DATABASE` este permis ID `null` la creare.

- [service/UserService.java](src/main/java/socialnetwork/service/UserService.java#L40): **40–48**
  `addUser` returneaza ID-ul atribuit de repository.

- [ui/Console.java](src/main/java/socialnetwork/ui/Console.java#L107): **107–113**
  Afisarea ID-ului in consola initiala. In GUI, acelasi ID apare in
  controller/EditUserController.java: 31-33.

### 4. Factory, configurare si erori

- [repository/RepositoryFactory.java](src/main/java/socialnetwork/repository/RepositoryFactory.java#L27): **27–53**
  Factory alege `DATABASE` / `FILE` / `MEMORY` din `repository.type` si transmite `db.url`,
  `db.user` si `db.password` repository-urilor JDBC.

- [src/main/resources/config.properties](src/main/resources/config.properties#L1): **1–6**; [build.gradle.kts](build.gradle.kts#L12): **12**
  Configuratia si driverul PostgreSQL 42.7.7.

- [ui/Console.java](src/main/java/socialnetwork/ui/Console.java#L71): **71–73**
  Mesajele erorilor in consola, fara stack trace. In Lab 7, afisarea este preluata de `MessageAlert`
  (vezi B5 mai jos).

## Lab 6 — Paginare

### 1. Abstractiile de paginare

- [util/paging/Pageable.java](src/main/java/socialnetwork/util/paging/Pageable.java#L3): **3–16**
  `pageNumber` si `pageSize`; pagina negativa sau dimensiunea <= 0 sunt respinse.

- [util/paging/Page.java](src/main/java/socialnetwork/util/paging/Page.java#L5): **5–15**
  Elementele paginii si numarul total de elemente.

- [util/paging/PagingRepository.java](src/main/java/socialnetwork/util/paging/PagingRepository.java#L6): **6–7**
  Extinde Repository cu `findAllOnPage(Pageable)`.

### 2. Paginarea utilizatorilor in SQL

- [repository/UtilizatorDbRepository.java](src/main/java/socialnetwork/repository/UtilizatorDbRepository.java#L126): **126–153**
  `PagingRepository<Long, User>`; `COUNT(*)` si SELECT cu `ORDER BY id LIMIT ?` `OFFSET` ? pe
  aceeasi conexiune, fara paginare in Java.

### 3. Paginarea prietenilor in SQL

- [repository/PrietenieDbRepository.java](src/main/java/socialnetwork/repository/PrietenieDbRepository.java#L116): **116–150**
  `findFriendsOnPage`: un singur statement SQL cu `JOIN users`, `id1 = ? OR id2 = ?`, `ORDER BY`,
  `LIMIT` si `OFFSET`. Totalul este pastrat si pentru o pagina goala. Interogarea acopera
  prieteniile indiferent de ordinea celor doua ID-uri.

### 4. Service, configurare si navigare

- [service/UserService.java](src/main/java/socialnetwork/service/UserService.java#L104): **104–110**; [service/FriendshipService.java](src/main/java/socialnetwork/service/FriendshipService.java#L82): **82–88**
  Metodele de service expun paginarea pentru `DATABASE`.

- [src/main/resources/config.properties](src/main/resources/config.properties#L7): **7**
  `page.size` stabileste dimensiunea paginii.

- [ui/Console.java](src/main/java/socialnetwork/ui/Console.java#L58): **58–65, 81–93, 116–134**
  Navigarea originala n/p/q si mesajul Pagina x din y.

- [StartApplication.java](src/main/java/socialnetwork/StartApplication.java#L36): **36–42**
  In Lab 7, `StartApplication` citeste si valideaza `page.size` in locul vechiului `Main`.

- [controller/MainController.java](src/main/java/socialnetwork/controller/MainController.java#L242): **242–303**
  GUI-ul reutilizeaza paginarea din Lab 6 pentru utilizatori si prieteni; actualizeaza totalul si
  revine pe o pagina valida dupa stergere.

## Lab 7 — GUI JavaFX

### A. Cerințe funcționale

#### A1. Utilizatori CRUD si paginare

- [src/main/resources/socialnetwork/main-view.fxml](src/main/resources/socialnetwork/main-view.fxml#L17): **17–38**
  `TableView` utilizatori, butoane Adauga/Modifica/Sterge si navigare pe pagini.

- [controller/MainController.java](src/main/java/socialnetwork/controller/MainController.java#L168): **168–190**
  Adaugare/modificare in formular separat si stergere cu confirmare.

- [src/main/resources/socialnetwork/edit-user-view.fxml](src/main/resources/socialnetwork/edit-user-view.fxml#L6): **6–17**; [controller/EditUserController.java](src/main/java/socialnetwork/controller/EditUserController.java#L12): **12**
  Acelasi formular primeste `null` la adaugare sau utilizatorul selectat la editare. ID-ul nu se
  editeaza; la adaugare este afisat ID-ul generat.

#### A2. Prieteni si cereri pentru utilizatorul curent

- [src/main/resources/socialnetwork/main-view.fxml](src/main/resources/socialnetwork/main-view.fxml#L39): **39–73**
  Utilizator curent, ID destinatar, prieteni paginati si cereri primite cu status.

- [controller/MainController.java](src/main/java/socialnetwork/controller/MainController.java#L191): **191–222**
  Trimiterea cererii si raspunsul APPROVED/REJECTED prin service.

- [controller/MainController.java](src/main/java/socialnetwork/controller/MainController.java#L271): **271–303**
  Selectia din tabel determina utilizatorul curent; prietenii si cererile lui sunt reincarcate.
  Cererile raspunse raman vizibile ca istoric.

### B. Cerințe non-funcționale

#### B1. Configurare JavaFX

- [build.gradle.kts](build.gradle.kts#L1): **1–5, 19–32**
  Plugin `org.openjfx.javafxplugin` 0.1.0, JavaFX 21.0.5 cu `javafx.controls` si `javafx.fxml`,
  `mainModule` socialnetwork si launcher `Main`.

- [src/main/java/module-info.java](src/main/java/module-info.java#L1): **1–10**
  Modulele JavaFX/JDBC; controller-ele sunt deschise pentru injectia FXML.

- [src/main/resources/socialnetwork/main-view.fxml](src/main/resources/socialnetwork/main-view.fxml); [src/main/resources/socialnetwork/edit-user-view.fxml](src/main/resources/socialnetwork/edit-user-view.fxml)
  Ferestre definite in FXML; stil comun in socialnetwork/style.css.

- [compile](compile); [run](run); [runDB](runDB); [java-env.sh](java-env.sh); [gradle/wrapper/gradle-wrapper.properties](gradle/wrapper/gradle-wrapper.properties)
  Scripturile folosesc Gradle pentru dependentele JavaFX/JDBC; detecteaza JDK-ul. Wrapper actualizat
  la Gradle 9.1 pentru JBR 25 de pe acest calculator.

#### B2. Arhitectura MVC + Observer

- [StartApplication.java](src/main/java/socialnetwork/StartApplication.java#L28): **28–73**
  Construieste repository-urile prin factory, apoi service-urile, si le transmite controller-ului
  prin `setServices`. Controllerele apeleaza numai service-uri.

- [utils/observer/Observable.java](src/main/java/socialnetwork/utils/observer/Observable.java); [Observer.java](src/main/java/socialnetwork/utils/observer/Observer.java); [ObservableSupport.java](src/main/java/socialnetwork/utils/observer/ObservableSupport.java); [utils/event/ChangeEvent.java](src/main/java/socialnetwork/utils/event/ChangeEvent.java)
  Interfete Observable/Observer si implementare comuna pentru notificari.

- [service/UserService.java](src/main/java/socialnetwork/service/UserService.java#L23): **23**; [service/FriendshipService.java](src/main/java/socialnetwork/service/FriendshipService.java#L23): **23**; [service/CererePrietenieService.java](src/main/java/socialnetwork/service/CererePrietenieService.java#L15): **15**
  Service-uri observabile; notifica dupa o modificare salvata cu succes.

- [controller/MainController.java](src/main/java/socialnetwork/controller/MainController.java#L112): **112–138**
  Controller `Observer`; se aboneaza/dezaboneaza la service-uri si reincarca `ObservableList`-urile.
  Selectia este pastrata dupa editare, dupa ID.

#### B3. Cereri de prietenie

- [domain/CererePrietenie.java](src/main/java/socialnetwork/domain/CererePrietenie.java#L6): **6–24**; [domain/RequestStatus.java](src/main/java/socialnetwork/domain/RequestStatus.java#L4): **4–6**
  Entitatea cu id, `fromId`, `toId`, status si date; enum PENDING/APPROVED/REJECTED.

- [friend_requests.sql](friend_requests.sql#L2): **2–17**; [database.sql](database.sql#L21): **21**
  Tabela cu ID generat, chei externe `ON DELETE CASCADE`, status validat si index unic pentru o
  singura cerere `PENDING` intre doi utilizatori, in orice sens.

- [repository/CererePrietenieDbRepository.java](src/main/java/socialnetwork/repository/CererePrietenieDbRepository.java#L19): **19–148**
  Implementeaza `Repository<Long, CererePrietenie>` prin interfata specializata
  `CererePrietenieRepository`: CRUD JDBC, cereri primite si verificarea duplicatelor.

- [repository/RepositoryFactory.java](src/main/java/socialnetwork/repository/RepositoryFactory.java#L55): **55–62**
  Factory construieste repository-ul cererilor din aceeasi configuratie DB.

- [service/CererePrietenieService.java](src/main/java/socialnetwork/service/CererePrietenieService.java#L28): **28–48**
  Respinge cererile catre sine, utilizatori inexistenti, prieteni existenti sau o pereche cu cerere
  `PENDING` in oricare sens. Trimiterea nu creeaza prietenia.

- [service/CererePrietenieService.java](src/main/java/socialnetwork/service/CererePrietenieService.java#L56): **56–73**
  Doar destinatarul poate raspunde, o singura data.

- [repository/CererePrietenieDbRepository.java](src/main/java/socialnetwork/repository/CererePrietenieDbRepository.java#L158): **158–204**
  `UPDATE` conditionat de `PENDING` si destinatar; `APPROVED` insereaza prietenia in aceeasi
  tranzactie. Eroarea produce rollback, fara stare partiala.

#### B4. CRUD utilizatori in GUI

- [controller/EditUserController.java](src/main/java/socialnetwork/controller/EditUserController.java#L19): **19–27**
  Formularul primeste utilizatorul selectat sau `null`; precompleteaza numele.

- [controller/EditUserController.java](src/main/java/socialnetwork/controller/EditUserController.java#L29): **29–47**
  Salveaza prin `addUser/updateUser`; erorile pastreaza formularul deschis.

- [service/UserService.java](src/main/java/socialnetwork/service/UserService.java#L69): **69–76**
  Actualizeaza numele, pastreaza ID-ul si notifica observerii.

- [controller/MainController.java](src/main/java/socialnetwork/controller/MainController.java#L242): **242–270**
  Reincarca tabelul si totalul paginilor; dupa stergerea ultimei linii de pe ultima pagina se
  afiseaza ultima pagina care mai exista.

#### B5. Tratarea exceptiilor

- [controller/MessageAlert.java](src/main/java/socialnetwork/controller/MessageAlert.java#L8): **8**
  Dialoguri comune pentru eroare, informatie si confirmare.

- [controller/MainController.java](src/main/java/socialnetwork/controller/MainController.java#L177): **177–220, 242–302**; [controller/EditUserController.java](src/main/java/socialnetwork/controller/EditUserController.java#L29): **29–40**; [StartApplication.java](src/main/java/socialnetwork/StartApplication.java#L67): **67–73**
  `ValidationException`, `RepositoryException` si `IllegalArgumentException` sunt afisate prin
  `MessageAlert`, cu mesaje specifice. Fara stack trace, catch gol sau catch (Exception e).
  `IOException` la incarcarea FXML este tratata separat.

## Verificări

- [src/test/java/socialnetwork/service/CererePrietenieServiceTest.java](src/test/java/socialnetwork/service/CererePrietenieServiceTest.java)
  Reguli de trimitere/raspuns, lipsa prieteniei la PENDING/REJECTED si notificari.

- [src/test/java/socialnetwork/controller/FxmlTest.java](src/test/java/socialnetwork/controller/FxmlTest.java)
  Incarcarea FXML si actiunile dezactivate cand nu exista selectie.

- [src/test/java/socialnetwork/repository/DatabaseIntegrationTest.java](src/test/java/socialnetwork/repository/DatabaseIntegrationTest.java)
  PostgreSQL real: CRUD, paginare, persistenta statusurilor, duplicate inverse, cascada, rollback si
  actualizarea controller-elor dupa editare/raspuns/stergere.

- [readme.txt](readme.txt)
  Pregatirea bazei, pornire si comenzi pentru teste. Testele JDBC folosesc doar o schema temporara
  in baza indicata prin `LAB7_TEST_DB_URL`.
