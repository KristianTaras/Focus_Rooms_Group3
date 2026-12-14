# Focus_Rooms_Group3
Team repository to be used for coding the Focus Rooms application.
Project will be made using Java Springboot framework for Backend, React for Frontend, PostgreSQL for Database and Docker compose for containerisation and easier deployment and scalability 
of said application.
Application will follow SOLID principles during it's coding for better quality of code.

Size of team: 3.

## Pokretanje lokalno

### Potrebno instalirati
- [Git](https://git-scm.com/)
- [Docker Desktop](https://www.docker.com/products/docker-desktop/) (mora biti upaljen)
- Java 17 (npr. `winget install EclipseAdoptium.Temurin.17.JDK`)
- [Node.js](https://nodejs.org/) (za frontend)

Maven nije potrebno instalirati, u `Backend` mapi je `mvnw`.

### 1. Baza (PostgreSQL)
Iz glavne mape repozitorija:
```bash
docker compose up -d
```
Zadani podaci za bazu su u `.env.example` (baza, korisnik i lozinka: `focusrooms`, port `5432`).
Ako ih želiš promijeniti, kopiraj `.env.example` u `.env` i uredi ga.

### 2. Backend (Spring Boot)
```bash
cd Backend
./mvnw spring-boot:run
```
Backend radi na http://localhost:8080. Tablice se u bazi naprave same pri pokretanju.

### 3. Frontend (React + Vite)
```bash
cd Frontend
npm install
npm run dev
```
Frontend radi na http://localhost:5173.

### Gašenje
- Backend i frontend: `Ctrl + C` u terminalu
- Baza: `docker compose down` (podaci ostaju spremljeni)
- Baza i brisanje svih podataka: `docker compose down -v`

## Oblikovni obrasci (Design Patterns)

### Račun: deaktivacija i brisanje (G3FR-363, Kristian Tino Taraš)

| Kategorija | Obrazac | Klasa | Problem koji rješava | Zašto baš taj obrazac |
|---|---|---|---|---|
| Kreacijski | Factory Method (Tino) | `Backend/src/main/java/hr/algebra/account/AccountClosure.java` (podklase `DeactivationClosure`, `DeletionClosure`) | Deaktivacija i brisanje imaju isti tijek (promijeni račun, objavi što se dogodilo), ali svaka stvara drugi događaj (`AccountDeactivatedEvent`, `AccountDeletedEvent`). | Zajednički tijek ostaje u nadklasi (`close()`), a podklasa u metodi `createEvent()` bira koji objekt nastaje. Nova vrsta zatvaranja računa je samo nova podklasa. |
| Strukturni | Facade (Tino) | `Backend/src/main/java/hr/algebra/account/AccountFacade.java` | Brisanje računa dira lozinku, korisnika, prijateljstva, profil, sliku, postavke, ocjene i pozivnice. | Controller poziva jednu metodu (`deactivate`, `reactivate`, `delete`), a fasada skriva sve podsustave i izvodi ih u jednoj transakciji. |
| Ponašajni | Observer (Tino) | `Backend/src/main/java/hr/algebra/account/cleanup/*Listener.java` (npr. `FriendshipCleanupListener`) | Kad se račun izbriše, više neovisnih dijelova sustava mora reagirati. | `AccountClosure` samo objavi `AccountDeletedEvent`, a svaki listener (`@EventListener`) počisti svoje podatke. Nova reakcija je novi listener, a objavljivač se ne mijenja. |

### Uklanjanje prijatelja (G3FR-366, Kristian Tino Taraš)

| Kategorija | Obrazac | Klasa | Problem koji rješava | Zašto baš taj obrazac |
|---|---|---|---|---|
| Ponašajni | Observer (Tino) | `Backend/src/main/java/hr/algebra/friend/FriendRemovalService.java` (subjekt), `Backend/src/main/java/hr/algebra/friend/FriendNotifier.java` i `Frontend/src/components/friends/FriendsPanel.jsx` (promatrači) | Kad jedan korisnik ukloni prijatelja, drugi mora odmah vidjeti promijenjen popis. | Servis samo objavi događaj `FRIEND_REMOVED`; notifier ga pošalje WebSocketom, a panel kod drugog korisnika, koji je pretplaćen na obavijesti, osvježi popis. Servis ne zna tko reagira. |
