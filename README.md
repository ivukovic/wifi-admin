# WiFi parametri — zadatak

U aplikaciji MojTelekom pretplatnik može dohvatiti parametre WiFi mreže postavljene na HT routeru koji je instaliran na korisnikovoj adresi.
Trenutno se ti parametri dohvaćaju i postavljaju putem SOAP servisa.

Zadatak je implementirati REST API prema priloženoj Swagger specifikaciji koja će biti wrapper oko SOAP backenda jer je u novoj verziji aplikacije dopuštena samo REST komunikacija.

Ovaj repozitorij sadrži WSDL i Swagger specifikacije servisa te mock vanjske platforme u docker-compose datoteci.

Samu backend aplikaciju potrebno je napraviti kao PR na ovaj GitHub repozitorij.

## Cilj zadatka

Kandidat implementira **REST API** koji:

- izlaže dvije metode opisane u [openapi/openapi.yaml](openapi/openapi.yaml);
- u pozadini, kao **SOAP klijent**, poziva vanjsku platformu opisanu u [wsdl/wifi-platform.wsdl](wsdl/wifi-platform.wsdl);
- mapira isti poslovni model iz REST JSON-a u SOAP poruke i obratno.

Operacija `updateCpeId` u SOAP-u i WSDL-u **mijenja WiFi konfiguraciju** CPE-a (SSID, pojas, šifriranje, lozinka itd.), iako naziv sadrži „CpeId“ — to je naziv operacije na platformi, ne samo promjena identifikatora.

## Arhitektura (tko što radi)

```text
Klijent (Postman / drugi servis)
        │  REST (JSON)
        ▼
  [Backend kandidata]
        │  SOAP 1.1 (XML) + SOAPAction
        ▼
  [Mock platforme — Mockoon u Dockeru]
```

- **REST** je nova definicija: `GET /wifi-parameter/{cpeId}` i `PUT /wifi-parameter`.
- **SOAP** je postojeća definicija prema platformi: operacije `getCpeID` i `updateCpeId` (vidi WSDL i `SOAPAction` zaglavlje).

## Pokretanje mocka (Docker Compose)

```bash
docker compose up -d
```

- Mock je dostupan na **http://localhost:8080/platform** (HTTP POST, SOAP 1.1).

Zaustavljanje:

```bash
docker compose down
```

### SOAP UI / Apache CXF i XML prefiksi

Mockoon čita polja iz **parsiranog XML-a** (isti model kao `xml-js`). Alati poput **SOAP UI** često generiraju **`soapenv:`** omot i **`v1:`** (ili drugi) prefiks za elemente u namespaceu platforme, dok curl primjeri u ovom README-u koriste **`soap:`** + **`tns:`**.

Mock podržava **oba** stila (automatski se grana po sadržaju zahtjeva). Ako i dalje ne dobijete očekivani odgovor nakon što ste promijenili `mockoon/platform-mock.json` ili ga ponovno generirali, učitajte datoteku u Mockoonu:

```bash
docker compose restart platform-mock
```

**SOAPAction** s navodnicima ili bez njih — regex u mocku i dalje prepoznaje `getCpeID` / `updateCpeId`.

## Primjer SOAP poziva (curl)

Zamijenite `CPE_001` jednim od seed `cpeId` iz mocka (vidi sljedeći odlomak).

**getCpeID** (SOAPAction mora odgovarati WSDL-u):

```bash
curl -s -X POST "http://localhost:8080/platform" \
  -H "Content-Type: text/xml; charset=utf-8" \
  -H "SOAPAction: http://wifi-admin.local/platform/v1#getCpeID" \
  -d '<?xml version="1.0" encoding="UTF-8"?>
<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/" xmlns:tns="http://wifi-admin.local/platform/v1">
  <soap:Body>
    <tns:GetCpeIdRequest>
      <tns:cpeId>CPE_001</tns:cpeId>
    </tns:GetCpeIdRequest>
  </soap:Body>
</soap:Envelope>'
```

**updateCpeId** (mock očekuje sve polja u `<tns:configuration>` radi predloška; za OPEN mreže pošaljite prazne ili dummy vrijednosti za opcionalna polja ako generator SOAP klijenta ne izostavlja elemente):

```bash
curl -s -X POST "http://localhost:8080/platform" \
  -H "Content-Type: text/xml; charset=utf-8" \
  -H "SOAPAction: http://wifi-admin.local/platform/v1#updateCpeId" \
  -d '<?xml version="1.0" encoding="UTF-8"?>
<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/" xmlns:tns="http://wifi-admin.local/platform/v1">
  <soap:Body>
    <tns:UpdateCpeIdRequest>
      <tns:configuration>
        <tns:cpeId>CPE_001</tns:cpeId>
        <tns:wifiBand>BAND_2_4_GHZ</tns:wifiBand>
        <tns:ssid>Office-2G</tns:ssid>
        <tns:encryptionType>WPA2_PSK</tns:encryptionType>
        <tns:password>moja-lozinka</tns:password>
      </tns:configuration>
    </tns:UpdateCpeIdRequest>
  </soap:Body>
</soap:Envelope>'
```

## Podaci u mocku (seed + in‑memory)

- U [mockoon/platform-mock.json](mockoon/platform-mock.json) postoji **data bucket** s najmanje **12** predefiniranih CPE zapisa (`CPE_001` … `CPE_012`) s različitim kombinacijama pojasa (2.4 / 5 GHz), šifriranja i lozinke.
- **`updateCpeId`** ažurira zapis u memoriji Mockoona (`setData` + `merge`). Nova lozinka vidljiva je na sljedećem **`getCpeID`** dok mock radi.
- **Restart kontejnera** (`docker compose restart`) ili novo pokretanje vraća **početne seed vrijednosti** iz JSON datoteke.
- Mock **ne zapisuje** runtime promjene natrag u datoteku na disku — to je ograničenje Mockoona, prikladno za ovaj zadatak.

## Očekivano ponašanje rješenja

- REST sloj usklađen s OpenAPI 3.0.3 (validacija, smisleni HTTP statusi za greške).
- SOAP klijent usklađen s WSDL-om (ispravna struktura `Envelope`/`Body`, `SOAPAction`, namespace `http://wifi-admin.local/platform/v1`).
- Rukovanje greškama platforme (SOAP fault, mrežni timeout) i mapiranje u REST odgovore.
- Rješenje mora biti u **Spring Boot** ili **Ktor** frameworku, napisano u Javi ili Kotlinu.
- Potiče se korištenje AI alata za generiranje rješenja; provjeravat će se razumljivost.

## Dodatni zadaci

- Izrada sloja baze podataka koji će spremati podatke s platforme te dohvat podataka o WiFi mreži vraćati iz baze, a ne s platforme.
- Izrada schedulera koji će sinkronizirati bazu i podatke s platforme u noćnim satima (konfigurabilno vrijeme i broj CPE-ova).
- Uspostavljanje mehanizama za logiranje, sigurnost i konfiguracijske profile.
- Izrada front-end projekta u Reactu koji poziva REST API.

## Kriteriji ocjene (smjernice)

- Ispravnost kontrakta (REST + SOAP) i čitljivost koda.
- Validacija poslovnih pravila (npr. lozinka vs. tip šifriranja) na REST sloju.
- Struktura projekta, testovi, dokumentacija pokretanja.

## Datoteke u repozitoriju

| Datoteka | Opis |
|----------|------|
| [openapi/openapi.yaml](openapi/openapi.yaml) | OpenAPI **3.0.3** za REST API |
| [wsdl/wifi-platform.wsdl](wsdl/wifi-platform.wsdl) | WSDL platforme (SOAP 1.1, document/literal) |
| [mockoon/platform-mock.json](mockoon/platform-mock.json) | Mockoon okruženje (generirano skriptom) |
| [docker-compose.yml](docker-compose.yml) | Mockoon CLI kontejner + backend servis |
| [backend/](backend/) | **Rješenje kandidata** — REST→SOAP backend (Spring Boot 4, Java 25) |
| [deploy/fly/](deploy/fly/) | Fly.io konfiguracija za cloud deploy (mock + API) |

---

# Rješenje kandidata

REST→SOAP wrapper implementiran u **Spring Boot 4.0 / Java 25 (LTS)**, u [`backend/`](backend/).
Izlaže dvije REST metode iz `openapi.yaml` i u pozadini poziva SOAP platformu iz `wsdl`-a.

- Detaljna dokumentacija (arhitektura, error-mapping, poslovna pravila, testovi): [`backend/README.md`](backend/README.md)
- Primjeri poziva: [`backend/requests.http`](backend/requests.http)

## Slojevi

```
controller (WifiController)                      → REST/JSON, validacija, HTTP statusi
service (IWifiService / impl.WifiService,        → poslovna pravila (lozinka vs. enkripcija),
         validator, PlatformSyncService)            cache-aside + write-through, noćni sync
  ├── persistence (Postgres read-cache)          → lozinka šifrirana at rest (AES-GCM)
  └── soap (WifiPlatformSoapClient)              → fault → iznimka (404/502)
        platform.generated (CXF wsdl2java)       → JAX-WS klijent + JAXB beanovi iz WSDL-a
```

Endpointi: `GET /wifi-parameter/{cpeId}` → SOAP `getCpeID`; `PUT /wifi-parameter` → SOAP `updateCpeId`.
Greške se mapiraju na **400 / 404 / 502** prema OpenAPI kontraktu.

**SOAP klijent je generiran iz WSDL-a** `cxf-codegen-plugin`-om (`wsdl2java`, pri buildu, u
`target/generated-sources/cxf`), pa uvijek prati kontrakt. `WifiPlatformSoapClient` je tanki adapter nad
generiranim portom. CXF već emitira `soap:` envelope; platform namespace pinamo na `tns` da mock razumije
zahtjev. Tri sitne prilagodbe zbog neuredog mocka (reset veze na `java.net.http` conduitu, `\n` prije
`<?xml?>`, nedeklariran `tns:` u faultu) izolirane su u `PlatformClientConfig` + `LenientSoapResponseInterceptor`
— detalji u [`backend/README.md`](backend/README.md).

## Implementirano (uključujući dodatne zadatke)

- **REST↔SOAP wrapper** — dva endpointa, validacija poslovnih pravila (lozinka vs. tip šifriranja), mapiranje grešaka na **400 / 404 / 502**.
- **Baza + cache** (dodatni zadatak): Postgres kao materijalizirani read-cache — `GET` se poslužuje iz baze (cache-aside + TTL), `PUT` je write-through prema platformi (izvor istine). Lozinka je **šifrirana at rest** (AES-GCM).
- **Noćni scheduler** (dodatni zadatak): `@Scheduled` sinkronizacija konfigurabilnog seta CPE-ova (vrijeme i broj preko configa); jedan neuspjeh se logira, sync nastavlja.
- **Logiranje i profili** (dodatni zadatak): correlation-id u logovima (MDC + AOP), `dev`/`prod` konfiguracija preko env varijabli (prod fail-fast bez tajni).
- **Resilience & observability:** native `@Retryable` (Spring Boot 4, bez lib-a; policy preko `platform.retry.*`) retryja transient SOAP greške s exponential backoffom (404 se ne retryja); AOP aspekt mjeri trajanje SOAP poziva; Micrometer metrika `platform.soap.calls` na `/actuator/metrics`.
- **Testovi:** unit (Surefire, `mvn test`) + integracijski `*IT` (Failsafe, `mvn verify`: WireMock stub platforme + **Postgres preko Testcontainersa**) — pokriva cache-hit, 404, i leniency interceptor. **JaCoCo** prag (≥ 80% linije / 55% grane) i **javadoc doclint** gate padaju build ako se prekrše.
- **CI:** GitHub Actions `mvn clean verify` (JDK 25) na svaki push/PR na `main` — jednom komandom prolaze svi gateovi (unit, IT, coverage, doclint).

### Sigurnost (svjesna odluka)

Priloženi OpenAPI ugovor ([openapi/openapi.yaml](openapi/openapi.yaml)) **ne definira nijednu security
shemu**, pa je REST API namjerno ostavljen otvorenim — 1:1 s kontraktom (endpointi ne traže autentikaciju).
Traženu „sigurnost" iz dodatnih zadataka pokrivam na slojevima koje ugovor ne propisuje:

- lozinka je **šifrirana at rest** (AES-GCM) — nikad se ne sprema u čistom tekstu;
- `prod` profil **fail-fast** odbija start bez obaveznih tajni (`SPRING_DATASOURCE_PASSWORD`, `WIFI_DB_SECRET`);
- servis je **stateless** — spreman za autentikaciju na rubu (API gateway / reverse proxy).

HTTP Basic (ili JWT) dodaje se trivijalno — jedan `SecurityFilterChain` bean — ali je izostavljen da
ponašanje ostane vjerno priloženom ugovoru. Detalji: [`backend/README.md`](backend/README.md#security).

### Preostalo (opcionalno)

- **React frontend** koji poziva REST API (dodatni zadatak) — nije implementiran.
- **Fly.io deploy** — konfiguracija postoji u [`deploy/fly/`](deploy/fly/), ali nije aktivno deployano.
- **HTTP autentikacija** — svjesno izostavljena (vidi *Sigurnost* gore).

## Kako pokrenuti

**A) Sve u Dockeru (preporučeno za ocjenjivanje)** — iz roota (build backenda + mock + Postgres):

```bash
docker compose up -d --build
# REST API: http://localhost:8081  |  mock (SOAP): http://localhost:8080/platform  |  Postgres: localhost:5432
curl -s http://localhost:8081/wifi-parameter/CPE_001
```

Interaktivna dokumentacija (Scalar) je na `/docs`, OpenAPI spec na `/openapi.yaml`, health na `/actuator/health`.

**B) Razvoj (mock + baza u Dockeru, app lokalno):**

```bash
docker compose up -d platform-mock postgres
cd backend && mvn spring-boot:run
```

**C) Cloud (Fly.io):** vidi [`deploy/fly/README.md`](deploy/fly/README.md).

### Varijable okoline

Zadane vrijednosti (A/B iznad) rade bez ikakve konfiguracije. U `prod` profilu
(`SPRING_PROFILES_ACTIVE=prod`) dvije tajne **nemaju default**, pa se app **ruši na startu** ako nedostaju:

| Varijabla (obavezna u prod) | Značenje |
|-----------------------------|----------|
| `SPRING_DATASOURCE_PASSWORD` | lozinka Postgres baze |
| `WIFI_DB_SECRET` | 32-bajtni AES ključ za šifriranje WiFi lozinke u bazi |

Ostale imaju default (override po okolini): `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`,
`PLATFORM_SOAP_ENDPOINT`, `APP_SYNC_CRON`. Puna tablica: [`backend/README.md`](backend/README.md#configuration).
