# SOLID u pretrazi korisnika (G3FR-365)

Autor: Grga Fernežir · Task: US-06 Pretraga, paginacija, profil

Pretraga korisnika ima filtre (tekst, studij, godina, predmet), poštuje vidljivost profila (US-12) i vraća rezultate po stranicama. Kod je u paketu `hr.algebra.search` (backend) i u `Frontend/src/components/search`, `hooks/useUserSearch.js` i `api/userSearchApi.js` (frontend).

```
GET /api/users/{userId}/search?q=ana&studyProgram=...&studyYear=3&subjectId=6&page=0&size=10
```

## Kako su dijelovi povezani

```
UserSearchController ──> UserSearch (sučelje)
                              │
                         UserSearchService
                    ┌─────────┼──────────────┬──────────────────────┐
     List<UserSearchFilter>  List<ProfileAccessPolicy>  UserPageSource   UserSearchResultMapper
     ├ TextQueryFilter       ├ PublicProfilePolicy      └ JpaUserPageSource
     ├ StudyProgramFilter    └ PrivateProfilePolicy        └ UserSearchRepository
     │                          (samo prijatelji)
     ├ StudyYearFilter
     ├ SubjectFilter
     └ ExcludeViewerFilter
```

---

## S – Single Responsibility (jedna klasa = jedna odgovornost)

Svaka klasa ima jedan razlog za promjenu:

| Klasa | Odgovornost |
|---|---|
| `UserSearchController` | čita HTTP parametre |
| `UserSearchCriteria` | čisti parametre (prazan tekst → `null`, granice za `page` i `size`) |
| `UserSearchService` | slaže pretragu od filtara i pravila vidljivosti |
| `TextQueryFilter`, `StudyYearFilter`… | svaki zna samo svoj uvjet |
| `PublicProfilePolicy`, `PrivateProfilePolicy` | svaka zna samo jedno pravilo vidljivosti |
| `FriendConditions` | zna samo kako provjeriti jesu li dvoje korisnika prijatelji |
| `UserSearchResultMapper` | pretvara korisnike u odgovor za frontend (profili jednim upitom) |
| `JpaUserPageSource` | jedina zna da podaci dolaze iz baze |

**Da krši princip:** jedna metoda u kontroleru koja čita parametre, gradi SQL s gomilom `if`-ova, provjerava vidljivost i ručno slaže JSON. Svaka promjena (novi filtar, novo pravilo, drugačiji odgovor) diralo bi istu metodu.

**Frontend – isto načelo:** `userSearchApi.js` samo razgovara sa serverom, `useUserSearch.js` drži stanje (filtri, stranica, odgađanje upita), a `UserSearchFilters`, `UserSearchResults` i `Pagination` samo prikazuju podatke.

## O – Open/Closed (otvoreno za proširenje, zatvoreno za izmjene)

```java
public interface UserSearchFilter {
    boolean appliesTo(UserSearchCriteria criteria);
    Specification<User> toSpecification(UserSearchCriteria criteria);
}
```

Spring sam skupi sve klase koje implementiraju sučelje u `List<UserSearchFilter>`, a servis ih samo prođe:

```java
for (UserSearchFilter filter : filters) {
    if (filter.appliesTo(criteria)) {
        specification = specification.and(filter.toSpecification(criteria));
    }
}
```

**Primjer proširenja:** filtar "samo korisnici koji su trenutno u sobi" bio bi nova klasa `InRoomFilter implements UserSearchFilter` s `@Component`. `UserSearchService` se **ne mijenja**. Isto vrijedi za vidljivost: nova razina `FRIENDS_ONLY` bila bi nova klasa `FriendsOnlyProfilePolicy`.

**Da krši princip:** `switch`/`if` po imenu filtra unutar servisa, pa svaki novi filtar znači mijenjanje servisa i rizik da se pokvari postojeća pretraga.

## L – Liskov Substitution (podklase zamjenjive za bazne)

```java
public interface ProfileAccessPolicy {
    ProfileVisibility visibility();
    Specification<User> visibleTo(Long viewerId);
}
```

Ugovor koji svaka implementacija poštuje: vraća **samo** korisnike svoje razine vidljivosti koje gledatelj smije pronaći, nikad ne baca iznimku i nikad ne vraća `null`. Zato ih servis koristi sve jednako, bez provjera tipa:

```java
Specification<User> visible = nobody;
for (ProfileAccessPolicy policy : policies) {
    visible = visible.or(policy.visibleTo(viewerId));
}
```

- `PublicProfilePolicy` – javni profili (i korisnici koji nikad nisu mijenjali postavku)
- `PrivateProfilePolicy` – privatni profili, koje mogu pronaći samo prijatelji (prihvaćen zahtjev, u bilo kojem smjeru)

Isto vrijedi za filtre: svaki `UserSearchFilter` se može zamijeniti drugim, a u testu (`UserSearchServiceTest`) servis radi i s lažnim filtrima.

Servis ne zna da privatno pravilo provjerava prijateljstvo – to je skriveno unutar `PrivateProfilePolicy` i pomoćne klase `FriendConditions`.

**Da krši princip:** npr. `PrivateProfilePolicy` koja baca `UnsupportedOperationException` ili vraća `null`, pa servis mora pisati `if (policy instanceof PrivateProfilePolicy)`.

## I – Interface Segregation (više manjih sučelja)

Pretrazi treba samo jedna operacija – "daj mi jednu stranicu korisnika":

```java
@FunctionalInterface
public interface UserPageSource {
    Page<User> findPage(Specification<User> specification, Pageable pageable);
}
```

- `UserSearchService` ovisi o tom jednom sučelju, a ne o cijelom `JpaRepository` sa `save`, `delete`, `flush`…
- `UserSearchRepository` nasljeđuje minimalni `Repository` (ne `JpaRepository`), pa kod pretrage ne može slučajno spremiti ili obrisati korisnika.
- Kontroler ovisi o sučelju `UserSearch` s jednom metodom.

**Da krši princip:** jedno veliko sučelje `UserService` s registracijom, prijavom, profilom, pretragom i lozinkom – svaka klasa koja treba samo pretragu ovisila bi o svemu ostalom.

## D – Dependency Inversion (ovisi o apstrakcijama, injektiraj ovisnosti)

`UserSearchService` sve dobiva kroz konstruktor, i to kao sučelja:

```java
public UserSearchService(List<UserSearchFilter> filters,
                         List<ProfileAccessPolicy> policies,
                         UserPageSource pages,
                         UserSearchResultMapper mapper,
                         UserRepository users)
```

Spring ubacuje konkretne implementacije (`JpaUserPageSource`, sve filtre i pravila). Najveća korist se vidi u testu `UserSearchServiceTest`: servis se testira **bez baze**, s lažnim izvorom podataka napisanim kao lambda:

```java
UserPageSource pages = (spec, pageable) -> new PageImpl<>(List.of(user(7L, "ana")), pageable, 21);
```

**Da krši princip:** `new UserSearchRepositoryImpl()` unutar servisa – servis se tada ne može testirati bez prave baze ni zamijeniti izvor podataka.

---

## Testovi

| Test | Što provjerava |
|---|---|
| `UserSearchIntegrationTest` | tekst (korisničko ime, ime, prezime, puno ime), svaki filtar i kombinacije, privatni profili skriveni od nepoznatih a vidljivi prijateljima (i u oba smjera, ne na zahtjev na čekanju), gledatelj se ne vidi, stranice i sortiranje, ispravljanje `page`/`size`, 404 i 400 |
| `UserSearchServiceTest` | servis s lažnim ovisnostima: koriste se samo filtri koji vrijede, pita se svako pravilo vidljivosti, nepostojeći korisnik |
| `UserSearchCriteriaTest` | čišćenje parametara |
| `userSearchApi.test.js`, `Pagination.test.jsx`, `FindPeoplePage.test.jsx` | frontend: slanje filtara, stranice, prikaz rezultata i grešaka |

## Prednosti (za prezentaciju)

1. **Lako proširenje** – novi filtar ili razina vidljivosti je nova klasa, postojeći kod se ne dira (O).
2. **Lako testiranje** – servis se testira bez baze jer ovisi o sučeljima (D, I).
3. **Manje grešaka** – svaka klasa je mala i radi jednu stvar, pa se promjena ne širi kroz cijeli kod (S).
4. **Sigurnost** – pretraga ne može mijenjati podatke jer nema pristup `save`/`delete` (I).
5. **Predvidljivost** – sva pravila vidljivosti se ponašaju jednako, servis ne treba posebne slučajeve (L).
