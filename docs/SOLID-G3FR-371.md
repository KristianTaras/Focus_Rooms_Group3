# SOLID u pozivnicama (G3FR-371)

Autor: Grga Fernežir · Task: US-15 Pozivnica, odabir prijatelja

Domaćin pri stvaranju sobe odabere prijatelje, a oni automatski dobiju pozivnicu, obavijest u aplikaciji (WebSocket) i mogu je prihvatiti ili odbiti. Kod je u paketu `hr.algebra.invitation`.

```
RoomService ──> InvitationSender (sučelje)
                     └ RoomInvitationService ──> List<InviteeRule>
                            │                     └ FriendsOnlyInviteeRule ──> FriendshipChecker (sučelje)
                            │                                                   └ RepositoryFriendshipChecker
                            └── objavi RoomInvitationEvent ──> InvitationNotifier (WebSocket, nakon spremanja)

RoomInvitationController ──> RoomInvitationService (prihvati / odbij)
                         └─> InvitationQueryService (popis primljenih)
```

## S – Single Responsibility

| Klasa | Odgovornost |
|---|---|
| `RoomService` | stvara sobu; o pozivnicama zna samo "pošalji ih" |
| `RoomInvitationService` | mijenja pozivnice (slanje, prihvaćanje, odbijanje) |
| `InvitationQueryService` | samo čita popis primljenih pozivnica |
| `InvitationNotifier` | samo dostavlja obavijest, i to tek kad je sve spremljeno |
| `FriendsOnlyInviteeRule` | samo provjerava je li pozvani prijatelj |
| `RoomInvitation` (model) | sam čuva svoja pravila prijelaza: samo PENDING → ACCEPTED/REJECTED |
| `InviteFriendsPicker`, `InvitationsPanel` (frontend) | odabir prijatelja u formi / popis pozivnica u bočnoj traci |

**Da krši princip:** `RoomService.create` koji sam provjerava prijateljstva, sprema pozivnice i šalje WebSocket poruke – svaka promjena obavijesti (npr. e-mail) dirala bi stvaranje sobe.

## O – Open/Closed

```java
public interface InviteeRule {
    void check(Room room, User invitee);
}
```

Spring skupi sva pravila u listu, a servis ih provjeri za svakog pozvanog. Novo pravilo (npr. "najviše 10 pozvanih" ili "pozvani mora imati javni profil") je nova klasa – `RoomInvitationService` se ne mijenja.

Isto vrijedi za obavijesti: servis samo **objavi događaj** `RoomInvitationEvent`. E-mail obavijest (u opisu taska je opcija) bila bi nova klasa `InvitationEmailNotifier` koja sluša isti događaj – servis i postojeći `InvitationNotifier` se ne mijenjaju.

## L – Liskov Substitution

Svako `InviteeRule` poštuje isti ugovor: samo provjerava i, ako uvjet nije ispunjen, baca `InvalidRoomException` sa svojom porukom – nikad ništa ne sprema i ne mijenja. Zato ih servis koristi sve jednako, a u testu `InviteeRulesTest` zamijenjena su običnim lambdama (jedno pravilo bilježi pozive, drugo odbija korisnika 3).

## I – Interface Segregation

- `RoomService` ne ovisi o cijelom `RoomInvitationService` (koji ima i prihvaćanje i odbijanje), nego o sučelju s jednom metodom:
  ```java
  public interface InvitationSender {
      List<RoomInvitationResponse> invite(Room room, Collection<Long> inviteeIds);
  }
  ```
- `FriendsOnlyInviteeRule` ovisi o `FriendshipChecker` (`areFriends(a, b)`), ne o cijelom servisu za prijateljstva.

## D – Dependency Inversion

Sve ovisnosti dolaze kroz konstruktor, kao sučelja: `RoomService` dobiva `InvitationSender`, `RoomInvitationService` dobiva `List<InviteeRule>`, `ApplicationEventPublisher` i `Clock`, a `FriendsOnlyInviteeRule` dobiva `FriendshipChecker`. Zato se `RoomInvitationService` u unit testu stvara s lažnim repozitorijima i pravilima, bez Springa i baze.

## Testovi

| Test | Što provjerava |
|---|---|
| `RoomInvitationIntegrationTest` | pozivnice pri stvaranju sobe, obavijest pozvanima, duplikati i domaćin se preskaču, soba bez pozvanih radi kao prije, samo prijatelji (inače se ne sprema ni soba), nepostojeći korisnik; popis primljenih, prihvati/odbij, ponovni odgovor 409, tuđa pozivnica 403, nepostojeća 404, zatvorena soba |
| `InviteeRulesTest` | pravilo "samo prijatelji" i provjera svih pravila bez baze |
| `InvitationsPanel.test.jsx`, `RoomScheduleForm.test.jsx` | prikaz, prihvaćanje i odbijanje pozivnica, obavijest uživo, odabir prijatelja u formi |
