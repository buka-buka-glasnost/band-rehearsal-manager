# Grupe i privatnost: plan rada

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Cilj:** Svako sa nalogom može da napravi grupu, pozove ljude linkom i vidi samo podatke svojih grupa.

**Arhitektura:** Novi model živi u novim tabelama, a `V2` u njih kopira stare podatke. Stari i novi API rade uporedo do zadatka 5, pa testovi prolaze posle svakog zadatka. Pristup proverava jedna klasa, `GroupAccess`, a svaki zapis se traži zajedno sa ID-jem grupe.

**Tehnologije:** Java 21, Spring Boot 4.1, Flyway, MySQL/MariaDB (H2 u testovima), Next.js 16, React 19. Bez novih biblioteka.

**Dizajn:** [2026-12-28-grupe-i-privatnost-design.md](../specs/2026-12-28-grupe-i-privatnost-design.md)

## Pravila za ceo plan

- Ko nije aktivan član grupe dobija 404, isto kao za nepostojeću grupu. Član bez prava dobija 403.
- Prava se čitaju iz baze pri svakom zahtevu, nikad iz tokena.
- Grupa uvek ima bar jednog vođu sa nalogom.
- Pozivnica: jedna po grupi, važi 7 dana, više korišćenja.
- API prima i vraća `record` objekte iz `dto`, ne entitete.
- `V1` se ne menja. Skripte rade na H2, MySQL 8.4 i MariaDB 10.4.
- Tekstovi interfejsa su na engleskom, izgled ostaje isti.
- Zadržava se postojeća podela: kontroler → `IXService`/`XService` → `IXRepository`.
- Kod dolazi posle testa koji pada. Svaki zadatak se završava sa `./gradlew test` ili `npm run build` i commitom.

## Na šta posebno paziti

1. **Dupli klik na „Join“ ili ponovno otvaranje linka:** korisnik ulazi u grupu, bez drugog upisa. (Zadatak 4)
2. **Dvoje istovremeno izabere isto ime:** prvi ga dobija, drugi vidi poruku da je zauzeto. (Zadatak 4)
3. **Uklonjen član ima otvorenu stranicu:** vidi da nema pristup i vraća se na početnu, bez prazne stranice. (Zadatak 7)
4. **Zlonamerna adresa u `/login?next=`:** posle prijave korisnik nikad ne napušta aplikaciju. (Zadatak 8)
5. **Ćirilica i slova poput Š, Đ, Ž u nazivima:** vraćaju se neizmenjena i na MySQL-u. (Zadatak 2)

## Model

Sve tabele imaju `id BIGINT AUTO_INCREMENT`, osim pozivnice.

| Tabela / entitet | Kolone |
|---|---|
| `music_groups` / `MusicGroup` | `name` obavezno, `type` VARCHAR(20) obavezno, `genre`, `founded_year` |
| `group_members` / `Member` | `group_id`, `user_id` null, `name` obavezno, `instrument` null, `role` VARCHAR(20), `active` BIT(1); UNIQUE(`group_id`,`user_id`) |
| `group_rooms` / `GroupRoom` | `group_id`, `name`, `address`, `capacity` |
| `group_rehearsals` / `GroupRehearsal` | `group_id`, `room_id`, `date`, `duration_minutes` |
| `group_attendances` / `GroupAttendance` | `rehearsal_id`, `member_id`, `present`; UNIQUE(`rehearsal_id`,`member_id`) |
| `group_invites` / `GroupInvite` | `group_id` PK, `token` VARCHAR(64) UNIQUE, `expires_at` DATETIME(6) |

`GroupType { BAND, FOLK_ENSEMBLE, CHOIR, ORCHESTRA, OTHER }`, `MemberRole { LEADER, MEMBER }`. Enum polja nose `@JdbcTypeCode(SqlTypes.VARCHAR)`, da bi `ddl-auto=validate` prolazio na MySQL-u.

---

### Zadatak 1: Nove tabele i prenos podataka

**Fajlovi:** napravi `db/migration/V2__groups.sql`, šest entiteta i dva enuma u `models`; test `MigrationV2Tests.java`.

**Daje:** tabele i entitete iz modela.

- [ ] **Test koji pada.** `MigrationV2Tests` koristi ubrizgani `DataSource` i Flyway sa šemom `migration_test`: migrira do 1, upiše podatke, migrira do 2, a na kraju obriše tu šemu. Tako radi i na H2 i na MySQL-u. Podaci: bendovi A i B; muzičar M u oba, N samo u B, P ni u jednom; sala S sa probama oba benda, sala T bez proba; prisustvo za M u A i za N na probi benda A; nalozi `ADMIN` i `USER`. Provere:
  - `keepsGroupIdsAndRehearsalCounts`: ID-jevi grupa jednaki ID-jevima bendova, broj proba i prisustava isti.
  - `adminLeadsEveryGroupAndUserLeadsNone`: jedan `LEADER` po grupi, `USER` nije ni u jednoj.
  - `sharedRoomIsCopiedPerGroup`: S i T postoje po jednom u obe grupe, svaka proba koristi salu svoje grupe.
  - `outsiderAttendanceBecomesFormerMember`: N u grupi A ima `active = 0` i svoje prisustvo.
  - `oldTablesAreUntouched`: P je i dalje u `musicians`.
- [ ] **Pokreni:** `./gradlew test --tests '*MigrationV2Tests'`. Očekivano: pada, nema `V2`.
- [ ] **Napiši `V2`.** Sve se kopira u nove tabele; stare se ne menjaju, jer nazivi njihovih stranih ključeva zavise od toga kako je baza nastala. Za povezivanje služe privremene kolone `legacy_musician_id` i `legacy_room_id`, koje se na kraju brišu. Ako postoji dva prisustva za isti par, zadržava se ono sa većim ID-jem. Zapisi bez benda se ne kopiraju. Prazan naziv postaje `Unnamed`.
- [ ] **Napiši entitete**, pokreni sve testove, commit.

### Zadatak 2: Grupe, pristup i članovi

**Fajlovi:** `GroupAccess`, `GroupService`, `MemberService`, `GroupController`, `MemberController`, `ForbiddenException`, repozitorijumi, DTO; izmena `SecurityConfig` i `GlobalExceptionHandler`; testovi `GroupApiTests.java`, `MemberApiTests.java`.

**Daje:**
```java
class GroupAccess {
    Member requireMember(Long groupId, String username); // 404
    Member requireLeader(Long groupId, String username); // 404 ili 403
}
record GroupResponse(Long id, String name, GroupType type, String genre, Integer foundedYear, MemberRole myRole, Long myMemberId) {}
record MemberResponse(Long id, String name, String instrument, MemberRole role, boolean hasAccount, boolean active) {}
record CreateGroupRequest(String name, GroupType type, String genre, Integer foundedYear, String myName) {}
record UpdateGroupRequest(String name, GroupType type, String genre, Integer foundedYear) {}
record MemberRequest(String name, String instrument) {}
record MemberRoleRequest(MemberRole role) {}
```

| Putanja | Ko |
|---|---|
| `GET /groups`, `POST /groups` | svako prijavljen |
| `GET /groups/{g}` · `PUT`, `DELETE` | član · vođa |
| `GET /groups/{g}/members` · `POST`, `PUT /{id}`, `DELETE /{id}` | član · vođa |
| `PUT .../members/{id}/role`, `POST .../members/{id}/unlink`, `POST .../members/{id}/restore` | vođa |
| `POST /groups/{g}/leave` | član |

- [ ] **Testovi koji padaju:**
  - `creatorBecomesLeader`, `listShowsOnlyMyGroups`
  - `outsiderGets404OnEveryPath`, `memberGets403OnEveryWrite`: prolaze kroz tabelu putanja
  - `memberIdFromAnotherGroupReturns404`
  - `lastLeaderCannotLeaveBeRemovedDemotedOrUnlinked`: 409, `A group needs at least one leader`
  - `twoLeadersDemotingEachOtherLeaveOneLeader`: dva istovremena zahteva, tačno jedan 409
  - `memberWithoutAccountCannotBecomeLeader`: 409
  - `removedMemberLosesAccessAndKeepsHistory`; bez prisustva se upis briše
  - `restoreBringsMemberBackWithoutAccount`
  - `groupWithRehearsalsCannotBeDeleted`: 409
  - `serbianNamesRoundTrip`: `КУД „Ђердан“` i `Žika Šćepanović`
- [ ] **Implementiraj.** `/groups/**`, `/invites/**` i `/my/**` traže samo prijavu. Provera poslednjeg vođe čita aktivne vođe upitom sa `PESSIMISTIC_WRITE`, jer običan upit na MySQL-u može da vidi staro stanje. `unlink` vraća prava na `MEMBER`.
- [ ] **Svi testovi prolaze, commit.**

### Zadatak 3: Sale, probe i prisustvo u grupi

**Fajlovi:** servis i kontroler za `GroupRoom`, `GroupRehearsal`, `GroupAttendance`; `UpcomingRehearsalController`; DTO; test `GroupResourcesApiTests.java`.

**Koristi:** `GroupAccess`. **Daje:**
```java
record RoomRequest(String name, String address, Integer capacity) {}
record RoomResponse(Long id, String name, String address, Integer capacity) {}
record RehearsalRequest(LocalDate date, Integer durationMinutes, Long roomId) {}
record RehearsalResponse(Long id, LocalDate date, Integer durationMinutes, Long groupId, String groupName, RoomResponse room) {}
record AttendanceRequest(Long rehearsalId, Long memberId, Boolean present) {}
record AttendanceResponse(Long id, RehearsalResponse rehearsal, Long memberId, String memberName, Boolean present) {}
```
Za `rooms`, `rehearsals` i `attendances`: `GET` i `POST /groups/{g}/X`, `PUT` i `DELETE /groups/{g}/X/{id}`. `GET /my/upcoming-rehearsals?from=YYYY-MM-DD` vraća probe svih mojih grupa po datumu.

- [ ] **Testovi koji padaju:**
  - `outsiderGets404AndMemberGets403`, za sve tri vrste
  - `idsFromAnotherGroupAreRejected`: tuđi zapis u putanji 404, tuđa sala, član ili proba u telu 400
  - `duplicateAttendanceReturns409`, `formerMemberCannotGetNewAttendance`: 400
  - `usedRoomAndRehearsalWithAttendanceCannotBeDeleted`: 409
  - `upcomingListsOnlyMyActiveGroups`
  - granice iz sadašnjih entiteta (trajanje 15–720, kapacitet 1–100): 400 sa `errors`
- [ ] **Implementiraj, svi testovi prolaze, commit.**

### Zadatak 4: Pozivnice

**Fajlovi:** `InviteService`, `InviteController`, DTO; test `InviteApiTests.java`.

**Daje:**
```java
record InviteResponse(String token, Instant expiresAt) {}
record InvitePreview(Long groupId, String groupName, boolean alreadyMember, List<UnclaimedMember> unclaimed) {}
record UnclaimedMember(Long id, String name, String instrument) {}
record JoinRequest(Long memberId, String name, String instrument) {} // memberId ili name
```
`GET`, `POST`, `DELETE /groups/{g}/invite` za vođu (`GET` bez aktivnog linka vraća 204); `GET /invites/{token}` i `POST /invites/{token}/join` za prijavljene. `join` vraća `GroupResponse`.

- [ ] **Testovi koji padaju:**
  - `joinWithNewName`, `joinClaimsExistingNameAndItsHistory`: uloga je `MEMBER`
  - `expiredReplacedRevokedAndUnknownLinksLookTheSame`: 404, `This invite link is no longer valid`
  - `previewRequiresLogin`: 401
  - `joiningTwiceKeepsOneMembership`: oba puta 200
  - `twoPeopleClaimingOneNameOnlyOneSucceeds`: drugi dobija 409, `Someone has already claimed that name`
  - `cannotClaimFormerMemberOrMemberOfAnotherGroup`: 400
- [ ] **Implementiraj.** Token je 32 nasumična bajta, URL-safe Base64. Red člana se zaključava pri preuzimanju imena. Prekršen UNIQUE(`group_id`,`user_id`) znači da je korisnik već član.
- [ ] **Svi testovi prolaze, commit.**

### Zadatak 5: Uklanjanje starog modela

**Fajlovi:** obriši stare kontrolere, servise, repozitorijume i entitete za bend, muzičara, salu, probu i prisustvo, `Role`, `CrudIntegrationTests` i `backend/band_manager.sql`; napravi `V3__drop_user_role.sql`; izmeni `AppUser`, `JwtService`, `AuthResponse`, `UserResponse`, `AuthService`, `AppUserDetailsService`, `SecurityConfig`, `DataInitializer`, `docker-compose.yml`, `AuthFlowIntegrationTests`; test `DataInitializerTests.java`.

- [ ] **Testovi koji padaju:** `oldPathsAreGone` (404); `tokenAndLoginResponseHaveNoRole`; `seedCreatesDemoGroupOnlyWhenNoneExist`; `seedGivesLeaderlessGroupsTheDemoAdmin`; `withoutSeedLeaderlessGroupsAreLoggedOnly`. Provere 400 i 404 iz `CrudIntegrationTests` prvo prebaci na nove putanje.
- [ ] **Implementiraj.** `V3` briše samo `users.role`. Demo grupa je „Plastic Elastic Fantastic“ sa salom, dve buduće probe i dva člana bez naloga; `admin` je vođa, `user` član.
- [ ] **Proveri na MariaDB:** probna baza sa podacima iz stare `band_manager.sql` (iz Git istorije) i admin nalogom. Aplikacija se podiže, a grupa je 3, proba 7 i prisustava 3.
- [ ] **Commit.**

### Zadatak 6: Klijent, osnova i početna

**Fajlovi:** izmeni `auth.js`, `tokenStorage.js`, `useResource.js`, `sections.js`, `AppShell.js`, `ui.js`, `app/page.js`; napravi `lib/group.js`, `app/groups/new/page.js`, `app/groups/[groupId]/layout.js`.

**Daje:** `useResource(path)` (`GET`/`POST path`, `PUT`/`DELETE path/{id}`); `useGroup() → { group, isLeader, reload }`; `groupSections(groupId)`.

- [ ] **Napravi.** Početna bez grupa: „Create your first group“ i napomena da se u postojeću ulazi preko linka. Sa grupama: „Next up“ sa nazivom grupe, kasnije probe i spisak grupa. Zaglavlje: naziv grupe, izbor druge, oznaka `Leader` ili `Member`. Ispravi i tekst o demo nalozima na prijavi.
- [ ] **Proveri:** `npm run build` prolazi. U pregledaču nov nalog vidi praznu početnu, pravi grupu i ulazi u nju. Commit.

### Zadatak 7: Klijent, stranice grupe

**Fajlovi:** pod `app/groups/[groupId]/` napravi `page.js` (preusmerava na `rehearsals`), `rehearsals`, `members`, `rooms`, `attendance`, `settings`; obriši pet starih stranica.

- [ ] **Napravi** od postojećih stranica, istim komponentama. `members`: instrument nije obavezan; oznake `Leader`, `No account`, `Former`; akcije za prava, odvajanje naloga, uklanjanje i vraćanje, uz potvrdu. `settings`: podaci o grupi, napuštanje i brisanje. Na 404 `layout.js` prikazuje „You don't have access to this group“ i link ka početnoj.
- [ ] **Proveri u pregledaču:** vođa menja sve, član nema dugmad za izmenu, a uklonjen član sa otvorenom stranicom posle sledeće radnje vidi poruku o pristupu. Build prolazi, commit.

### Zadatak 8: Klijent, pozivnica

**Fajlovi:** napravi `components/InvitePanel.js`, `app/join/[token]/page.js`, `lib/nextPath.js`; izmeni `AppShell.js`, `login/page.js`, `register/page.js`.

**Daje:** `safeNextPath(value: string | null) → string`: vraća putanju samo ako je `new URL(value, origin)` na istom `origin`-u i počinje sa `/`, inače `/`.

- [ ] **Napravi.** Panel na `members`: kopiranje, datum isteka, zamena i gašenje linka. `join`: izbor svog imena ili novo ime; postojeći član ide pravo u grupu. Prelaz između prijave i registracije čuva `next`.
- [ ] **Proveri:** `next` sa vrednostima `https://example.com`, `//example.com`, `/\example.com` i `javascript:alert(1)` vodi na `/`. Drugi nalog se registruje preko linka i završava u grupi. Build prolazi, commit.

### Zadatak 9: Dokumentacija i završna provera

**Fajlovi:** `README.md`, Postman kolekcija, `docs/screenshots`.

- [ ] **Ažuriraj** opis, model, API, prava, pokretanje bez `band_manager.sql` i slike ekrana.
- [ ] **Proveri celinu:** testovi na H2 i MariaDB; u pregledaču dva naloga, dve grupe, i širina 375 px bez horizontalnog pomeranja stranice.
- [ ] **Pregled cele grane**, ispravke, commit. PR se otvara tek kad vlasnik projekta to zatraži.
