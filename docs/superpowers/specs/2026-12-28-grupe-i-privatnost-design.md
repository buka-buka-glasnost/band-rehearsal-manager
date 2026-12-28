# Grupe i privatnost (korak 2)

Status: odobren 28.12.2026.

Oznaka **[predlog]** stoji uz odluke o kojima nismo razgovarali. Njih posebno proveri.

## Zašto

Danas svaki nalog vidi sve bendove, muzičare i probe, a menja ih samo jedan globalni admin. Zato aplikaciju ne može da koristi više nepovezanih grupa. Posle ovog koraka KUD ili bend može sam da počne, pozove svoje ljude i bude siguran da ostali ne vide njegove podatke.

## Šta treba da važi na kraju

- Svako ko ima nalog može da napravi grupu i postaje njen vođa.
- Korisnik vidi samo grupe u kojima je član.
- Vođa poziva ljude linkom.
- Isti model služi i bendu i KUD-u.
- Postojeći podaci su sačuvani.

**Ne ulazi u ovaj korak:** vreme početka probe i preklapanje (korak 3), „dolazim / ne dolazim“ (korak 4), srpski interfejs i preuređenje za telefon (korak 5), imejl, resetovanje lozinke i gašenje demo naloga (korak 6). Podgrupe, nalozi za decu i članarine čekaju razgovor sa KUD-om.

**Bio bi neuspeh:** da neko, makar i direktnim pozivom API-ja, dođe do podataka tuđe grupe; ili da vođa benda mora da podešava stvari koje trebaju samo KUD-u.

## Razmotreni pristupi

- **A, izabran: preurediti postojeći model.** Bend postaje grupa, a muzičar član grupe. Menjaju se baza, API i skoro svi ekrani, ali ostaje jedan jasan model.
- **B: dodati grupe pored bendova.** Manje posla sada, ali bi ista osoba postojala i kao muzičar i kao korisnik, a KUD bi ostao „bend“.

A je izabran jer još nema pravih korisnika, pa je velika promena sada najjeftinija.

## Pojmovi

- **Grupa:** naziv i tip (bend, KUD, hor, orkestar, drugo). Žanr i godina osnivanja nisu obavezni.
- **Član:** osoba u jednoj grupi. Ima ime, instrument ili ulogu u ansamblu (neobavezno) i prava: vođa ili član. Može, ali ne mora, da bude povezan sa nalogom.
- **Nalog:** jedan po osobi, može da bude član više grupa. Globalne uloge `ADMIN` i `USER` se ukidaju.
- **Sala:** pripada jednoj grupi.

## Ko šta sme

| | Vođa | Član | Neko van grupe |
|---|---|---|---|
| Vidi članove, sale, probe i prisustvo | da | da | ne |
| Menja grupu, članove, sale, probe i prisustvo | da | ne | ne |
| Pravi i gasi pozivnicu | da | ne | ne |
| Postavlja i skida vođe | da | ne | ne |
| Napušta grupu | da, ako ima još vođa | da | – |

- Grupa uvek ima bar jednog vođu. Poslednji ne može da ode, da bude uklonjen niti da izgubi prava. To važi i kada dva vođe odlaze istovremeno.
- Vođa može da bude samo član sa nalogom.
- **[predlog]** Član vidi i prisustvo ostalih članova.
- **[predlog]** Grupa može da se obriše samo ako nema proba, kao što danas važi za bend.

## Pozivnica

1. Vođa klikne „Pozovi članove“ i kopira link.
2. Osoba otvori link. Ako nije prijavljena, prijavi se ili registruje, pa se vraća na isti link.
3. Vidi naziv grupe i izabere svoje ime sa spiska članova bez naloga, ili upiše novo.
4. Postaje običan član. Ko je već u grupi, link ga samo odvede u nju.

- **[predlog]** Grupa ima jedan aktivan link. Važi 7 dana i može da ga koristi više ljudi. Vođa može da ga ugasi ili zameni novim, posle čega stari ne radi.
- **[predlog]** Ako neko izabere tuđe ime, vođa može da odvoji nalog od tog člana. Istorija ostaje uz ime.
- Neispravan, istekao i ugašen link daju istu poruku. Naziv grupe i imena vide se tek posle prijave.
- Link je nasumičan i ne može da se pogodi. U bazi se čuva čitljiv, da bi vođa mogao ponovo da ga kopira.

## Uklanjanje člana

Uklonjen član odmah gubi pristup. Ako ima zabeleženo prisustvo, ostaje u istoriji kao bivši član, a nalog se odvaja. Ako nema, upis se briše. Isto važi kada neko sam napusti grupu.

**[predlog]** Vođa može da vrati bivšeg člana na spisak. Ta osoba zatim preko pozivnice ponovo izabere svoje ime i nastavlja sa istom istorijom.

## Ekrani

Izgled ostaje isti. Novi tekstovi su na engleskom dok se ceo interfejs ne prevede u koraku 5.

- **Početna:** bez grupa nudi pravljenje prve grupe i objašnjava da se u postojeću ulazi preko linka. Sa grupama prikazuje sledeću probu iz svih grupa korisnika, uz naziv grupe, i spisak grupa.
- **Pravljenje grupe:** naziv, tip i ime pod kojim se korisnik vidi u grupi.
- **Unutar grupe:** probe, članovi, sale, prisustvo i podešavanja. U zaglavlju je naziv grupe i prelazak na drugu. Zasebne stranice „Bands“ i „Musicians“ nestaju.
- **Članovi:** vide se vođe i ko još nema nalog. Tu je i pozivnica.
- **Pozivnica:** posebna stranica koju otvara link.
- Oznaka „Admin / Read-only“ postaje „Leader / Member“ i zavisi od otvorene grupe.

## API i bezbednost

- Sve što pripada grupi nalazi se ispod `/groups/{groupId}/...` (`members`, `rooms`, `rehearsals`, `attendances`, `invite`). Stare putanje se uklanjaju, jer ih koristi samo ovaj klijent.
- Pristup se proverava na jednom mestu, na serveru, pri svakom zahtevu. Prava se čitaju iz baze, ne iz tokena, pa promena važi odmah.
- Ko nije član dobija **404**, isto kao za grupu koja ne postoji. Član bez prava dobija **403**.
- Svaki zapis se traži zajedno sa grupom. Ne može da se zakaže proba u tuđoj sali niti upiše prisustvo tuđem članu.
- API prima i vraća posebne objekte umesto entiteta baze, da ne bi slučajno otkrio nova polja.
- Uloga se uklanja iz naloga, tokena i odgovora na prijavu.

## Prenos postojećih podataka

Nova Flyway skripta `V2`. `V1` se ne menja.

- Svaki bend postaje grupa tipa „bend“ i zadržava svoj ID.
- Svaki par muzičar–bend postaje član te grupe, bez naloga.
- Nalozi sa ulogom `ADMIN` postaju vođe svih prenetih grupa. Nalozi sa ulogom `USER` ne dobijaju pristup nijednoj.
- Sala se kopira u svaku grupu koja je u njoj imala probu. Neiskorišćena se kopira u sve grupe.
- Probe i prisustvo se vezuju za nove zapise. Ako je prisustvo upisano nekome ko nije u tom bendu, ta osoba postaje bivši član, da se zapis ne izgubi.
- Stare tabele muzičara i veza sa bendovima ostaju netaknute. Brišu se tek u nekoj kasnijoj skripti, pa ni muzičar bez benda nije izgubljen.

**Demo podaci [predlog]:** `band_manager.sql` pravi staru šemu, pa se izbacuje. Umesto njega, kad je `APP_SEED_ENABLED` uključen, aplikacija pravi demo naloge i jednu demo grupu ako ne postoji nijedna grupa. `admin` joj je vođa, a `user` član. Ako posle prenosa neka grupa nema vođu, jer admin nalog nije postojao, vođa postaje demo `admin`. Kad je opcija isključena, a takva grupa postoji, aplikacija to jasno upisuje u log.

## Kako se proverava

- Za svaku putanju: neko van grupe dobija 404, član pri izmeni 403, a vođa uspeva.
- Mešanje ID-jeva iz dve grupe ne prolazi ni za čitanje ni za izmenu.
- Poslednji vođa ne može da ode, ni pri dva istovremena zahteva.
- Pozivnica: ispravna, istekla, ugašena, zamenjena, ponovljena i preuzimanje imena koje je neko već uzeo.
- `V2` nad bazom sa starim podacima, uključujući salu koju deli više bendova i prisustvo nekoga van benda. Broj proba i prisustava mora da ostane isti.
- Testovi prolaze na H2 i MySQL 8.4. Ceo put se prolazi u pregledaču sa dva naloga, i na širini telefona.

## Prepušteno onome ko gradi

Nazivi tabela i klasa (`groups` je rezervisana reč u MySQL 8), raspored komponenti, tačan tekst poruka i redosled rada. README i Postman kolekcija moraju da prate promene.
