# Nyugtakezelő

Nyugták létrehozása a Számlázz.hu Agent API-n keresztül, tárolás saját adatbázisban, listázás és részletek.

- `receipt-creation-backend` – Spring Boot 4 (Java 21), fájl alapú H2 DB (`receipt-data` volume), springdoc
- `receipt-creation-frontend` – Angular 22 + Angular Material

## Indítás

```bash
docker compose up -d --build
```

A konténerek a háttérben futnak; naplók: `docker compose logs -f`, leállítás: `docker compose down`.

A backend beállításai a `backend.env` fájlban vannak (alapból a feladatban megadott demo Agent kulccsal), külön előkészítés nem kell.

## URL-ek

| | |
|---|---|
| Frontend | http://localhost:4200 |
| Backend API | http://localhost:8080/api/receipts |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI | http://localhost:8080/api-docs |
| H2 konzol | http://localhost:8080/h2-console (JDBC URL: `jdbc:h2:file:/app/data/receipts`, user: `sa`, jelszó üres) |

## Nyugta lista: lapozás és rendezés

A lista lapozása és rendezése a backenden történik: `GET /api/receipts?page=0&size=10&sort=issueDate&direction=desc`

| Paraméter | Alapérték | Leírás |
|---|---|---|
| `page` | `0` | Oldal sorszáma (0-tól) |
| `size` | `10` | Oldalméret (1–100) |
| `sort` | `issueDate` | Rendezési mező: `receiptNumber`, `issueDate`, `netTotal`, `grossTotal` |
| `direction` | `desc` | Rendezési irány: `asc` vagy `desc` |

A válasz: `{ content, page, size, totalElements, totalPages }`. Azonos rendezési értékeknél az azonosító dönt, így a sorrend lapozáskor stabil. Érvénytelen paraméterre 400-as hibaválasz jön.

## Konfiguráció (környezeti változók, `backend.env`)

| Változó | Alapérték | Leírás |
|---|---|---|
| `SZAMLAZZ_AGENT_KEY` | – (a `backend.env`-ben a demo fiók kulcsa) | Számlázz.hu Agent kulcs; a kódban nincs alapérték, nélküle a létrehozás 502-vel elutasul |
| `SZAMLAZZ_PDF_DOWNLOAD` | `false` | PDF kérése; ha `true`, a PDF a részletek oldalon letölthető |
| `SEED_DATA_ENABLED` | `true` | Üres DB esetén induláskor betölti a teszt nyugtákat (`src/main/resources/seed/receipts.json`) |
| `SPRING_DATASOURCE_URL` | `jdbc:h2:file:/app/data/receipts` | Adatbázis (lokális futtatáskor `./data/receipts`) |
| `SZAMLAZZ_TRUSTSTORE_LOCATION` / `_PASSWORD` | beépített / `changeit` | Saját truststore a Számlázz.hu HTTPS híváshoz |

## Hogyan történik a Számlázz.hu hívás

1. A frontend `POST /api/receipts` kérést küld (fejléc + tételek egységárral, mennyiséggel, ÁFA-kulccsal, valamint egy `callId` idempotencia kulccsal).
2. A backend kiszámolja a tételenkénti nettó/ÁFA/bruttó összeget (forintnál egész, devizánál 2 tizedes), és összeállítja az `xmlnyugtacreate` XML-t a dokumentált, kötött mezősorrenddel (`beallitasok`: `szamlaagentkulcs`, `pdfLetoltes`; `fejlec`: `hivasAzonosito`, `elotag`, `fizmod`, `penznem`, …; `tetelek`).
3. Az XML-t `multipart/form-data` kérésben, fájlként küldi a `https://www.szamlazz.hu/szamla/` címre, az `action-szamla_agent_nyugta_create` mezőben. A HTTPS kapcsolat a projektben tárolt truststore-t használja (`src/main/resources/truststore`).
4. A válasz (`xmlnyugtavalasz`) `sikeres` mezőjét vizsgálja: hiba esetén a `hibakod`/`hibauzenet` 422-es válaszként megy vissza, kommunikációs hibánál 502. Ha a Számlázz.hu szerint a hívásazonosító már létezik (338-as hiba, pl. egy időtúllépés miatt nálunk el nem mentett korábbi kérés után), a backend a nyugtát `xmlnyugtaget` hívással (`action-szamla_agent_nyugta_get`, `hivasAzonosito` alapján) lekérdezi és azt menti, 200-as válasszal (a nyugta a korábbi kérés adataival jött létre, nem a mostaniéval); ha ez nem sikerül, 409-et ad.
5. Siker esetén a válaszban kapott adatokat (nyugtaszám, Számlázz.hu azonosító, kelt, tételek, ÁFA-összesítő, összegek, opcionálisan PDF – ez külön táblában) menti a saját DB-be. Azonos `callId`-vel érkező ismételt kérés a már mentett nyugtát adja vissza, nem hív újra.

A lista és a részletek oldal kizárólag a saját DB-ből olvas.

## Adatbázis

Az adatok a `receipt-data` Docker volume-ban maradnak meg újraindítás után. Teljes törlés (új teszt adatokkal induláskor):

```bash
docker compose down -v
```
