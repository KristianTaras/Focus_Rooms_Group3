# Testiranje i pokrivenost koda

Dokument opisuje kako se pokreću testovi, gdje završe izvještaji o pokrivenosti i koji pragovi moraju biti zadovoljeni.

## Pokretanje testova

### Backend (JUnit + Mockito + JaCoCo)

```
cd Backend
./mvnw test        # samo testovi
./mvnw verify      # testovi + izvještaj + provjera praga od 80 %
```

Testovi koriste H2 bazu u memoriji (profil `test`), pa nije potrebno pokretati PostgreSQL ni Docker.

### Frontend (Vitest + React Testing Library)

```
cd Frontend
npm test              # samo testovi
npm run test:coverage # testovi + izvještaj + provjera praga od 80 %
```

## Izvještaji o pokrivenosti

| Dio | Alat | Gdje završi izvještaj |
|---|---|---|
| Backend | JaCoCo 0.8.13 | `Backend/target/site/jacoco/index.html` (uz `jacoco.csv` i `jacoco.xml`) |
| Frontend | Vitest v8 coverage | `Frontend/coverage/index.html` (uz `lcov.info` i `coverage-summary.json`) |

HTML izvještaj otvori se dvoklikom u pregledniku. Mape s izvještajima nisu u gitu.

U CI-ju se oba izvještaja spremaju kao artifact (`backend-coverage`, `frontend-coverage`) i mogu se skinuti sa stranice pokretanja.

## Pragovi

Prag je **80 %** i vrijedi za klase, metode, linije i grananja. Ako pokrivenost padne ispod, build pada.

- Backend: `jacoco-maven-plugin`, cilj `check` u fazi `verify` (`Backend/pom.xml`)
- Frontend: `test.coverage.thresholds` u `Frontend/vite.config.js`

## Trenutno stanje

| Mjerilo | Backend | Frontend |
|---|---|---|
| Klase | 100 % | – |
| Metode / funkcije | 97.6 % | 93.2 % |
| Linije | 98.0 % | 96.4 % |
| Grananja | 88.6 % | 93.4 % |

Broj testova: **395** na backendu (53 testne klase) i **412** na frontendu (62 testne datoteke).

## Vrste testova

**Unit testovi s mockovima** provjeravaju jednu klasu ili komponentu izoliranu od okoline. Ovisnosti se zamjenjuju lažnima (`mock(...)` na backendu, `vi.mock(...)` na frontendu) kako bi test bio brz i kako bi provjerio samo logiku te klase.

Primjer (backend): `ChatSocketControllerTest` — `ChatService` i `SimpMessagingTemplate` su mockovi, pa test provjerava samo što kontroler radi s porukom, bez baze i bez prave WebSocket veze.

Primjer (frontend): `VisibilityToggle.test.jsx` — `settingsApi` je mockan, pa se provjerava ponašanje prekidača bez pravog poziva na server.

**Integracijski testovi bez mockova** pokreću pravi Spring kontekst i H2 bazu te idu kroz cijeli put zahtjeva, od kontrolera do baze.

Primjer: `NoteExportIntegrationTest` — `@SpringBootTest` s `MockMvc`, stvarni servisi i stvarna baza; provjerava izvoz bilješke od HTTP zahtjeva do sadržaja datoteke.

## CI/CD

`.github/workflows/ci.yml` se pokreće na svaki push i pull request prema `main` i ima dva posla:

1. **Backend** — `./mvnw -B verify`, zatim ispis postotaka pokrivenosti iz `jacoco.csv`
2. **Frontend** — `npm ci`, ESLint, `npm run test:coverage`, zatim ispis postotaka iz `coverage-summary.json`

Postoci se ispisuju u logu i u sažetku pokretanja. Ako testovi padnu ili pokrivenost padne ispod 80 %, posao je crven i pull request se ne može spojiti kao zelen.
