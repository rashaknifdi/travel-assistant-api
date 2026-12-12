# Travel Assistant – Weather‑Based Activity Recommendation API

## Översikt

Travel Assistant är en väderbaserad rekommendationsmotor byggd med Spring Boot och WebFlux.  
Applikationen hämtar aktuellt väder för en given stad och rekommenderar aktiviteter baserat på väderförhållandena.  
Väderdata hämtas från WeatherAPI och aktiviteter hämtas från Geoapify Places API.

Projektet demonstrerar:

-   integration med externa API:er
-   reaktiv programmering (Mono/Flux)
-   datamappning mellan tjänster
-   logik kopplad till väder
-   strukturerade JSON‑svar

## Funktionalitet

1.  Användaren skickar in en stad via query‑parametern `location`.
2.  Backend hämtar:
3.  -   väderförhållande
    -   temperatur
    -   latitud och longitud
4.  Baserat på vädret väljs en kategori:
5.  -   Dåligt väder → museum
    -   Bra väder → sightseeing
6.  Geoapify returnerar aktiviteter i närheten baserat på vald kategori.
7.  Backend returnerar ett JSON‑svar med stad, väder, temperatur och aktiviteter.

## API‑anrop

### Endpoint

Kod

GET /api/recommendations?location={stad}

### Exempel

Kod

http://localhost:8080/api/recommendations?location=malmö

## Väder → Kategori‑logik

| Väder         | Kategori             | Beskrivning        |
| ------------- | -------------------- | ------------------ |
| Rain          | entertainment.museum | Inomhusaktiviteter |
| Snow          | entertainment.museum | Inomhusaktiviteter |
| Thunder       | entertainment.museum | Inomhusaktiviteter |
| Sunny         | tourism.sights       | Utomhusaktiviteter |
| Cloudy        | tourism.sights       | Sightseeing        |
| Partly Cloudy | tourism.sights       | Sightseeing        |

### Kod

```java

private String mapWeatherToCategory(WeatherResponse weather) {  
String condition = weather.getCondition().toLowerCase();  
if (condition.contains("rain") || condition.contains("snow") || condition.contains("thunder")) {  
return "entertainment.museum";  
}  
return "tourism.sights";  
}
```
## Exempel på JSON‑svar

```json

{  
"city": "malmö",  
"weatherCondition": "Partly Cloudy",  
"temperature": 14.8,  
"activities": \[  
{  
"name": "Lugnet",  
"category": "tourism.sights",  
"address": "Lugnet, Storgatan, 211 41 Malmö, Sweden"  
},  
{  
"name": "Minnessten",  
"category": "tourism.sights",  
"address": "Minnessten, Södra Bulltoftavägen, 212 19 Malmö, Sweden"  
},  
{  
"name": "Sankta Birgittas kapell",  
"category": "tourism.sights",  
"address": "Sankta Birgittas kapell, Scheelegatan 38E, 213 64 Malmö, Sweden"  
},  
{  
"name": "Raoul Wallenbergs Park",  
"category": "tourism.sights",  
"address": "Raoul Wallenbergs Park, Lilla Nygatan, 205 60 Malmö, Sweden"  
},  
{  
"name": "Rosengårds herrgård",  
"category": "tourism.sights",  
"address": "Rosengårds herrgård, Tornérhjelms väg, 213 68 Malmö, Sweden"  
}  
\]  
}

```
# Testning

Projektet innehåller en omfattande testsvit som verifierar hela resiliensflödet i applikationen.  
Testerna använder:

-   ****MockWebServer**** – simulerar Weather API och Activity API
-   ****Resilience4j**** – testar retry, fallback och circuit breaker
-   ****StepVerifier**** – testar reaktiva flöden
-   ****JUnit 5**** – med ordnade tester (`@TestMethodOrder`)
-   ****DynamicPropertySource**** – injicerar mock‑URL:er i Spring Boot

Alla tester körs i profilen ****test****.

## ✔ 1. Happy Path – båda API:erna fungerar

****Test:**** `testHappyPath()`  
****Scenario:**** Båda API:erna returnerar giltiga svar.

Testet verifierar att:

-   väder = __Cloudy__
-   temperatur = __15.5°C__
-   aktivitet = __Folkets Park__
-   inga fallback‑värden används

## ✔ 2. Weather Fallback – Weather API misslyckas

****Test:**** `testWeatherFallbackWhenApiFails()`  
****Scenario:**** Weather API returnerar ****500**** tre gånger (retry = 3).

Förväntat resultat:

-   fallback‑väder = ****Sunny****
-   fallback‑temperatur = ****20.0****
-   aktiviteter hämtas från Activity API

## ✔ 3. Activity Fallback – Activity API misslyckas

****Test:**** `testActivityFallbackWhenApiFails()`  
****Scenario:****

-   Weather API fungerar
-   Activity API returnerar ****500**** tre gånger

Förväntat resultat:

-   väder = __Rainy__
-   fallback‑aktivitet = ****"Take a walk"****
-   exakt 1 fallback‑aktivitet returneras

## ✔ 4. Circuit Breaker – öppnar efter upprepade fel

****Test:**** `testCircuitBreakerOpens()`  
****Scenario:****

-   5 anrop görs
-   varje anrop gör 3 retry → totalt ****15 fel****
-   Circuit Breaker går till ****OPEN****

Förväntat resultat:

-   CircuitBreaker state = ****OPEN****
-   nästa anrop returnerar fallback ****omedelbart**** (< 100 ms)
-   fallback‑väder = ****Sunny****

## Teknisk testsetup

### MockWebServer

Två servrar startas innan alla tester:

-   `weatherMockServer`
-   `activityMockServer`

De stoppas efter alla tester.

### DynamicPropertySource

Mock‑URL:er injiceras i Spring Boot:

Kod

weather.api.base-url = http://localhost:{mockPort}  
activity.api.base-url = http://localhost:{mockPort}

### Reset av Circuit Breakers

Varje test börjar med:

Kod

weatherCircuitBreaker.reset()  
activityCircuitBreaker.reset()

Det garanterar att varje test körs isolerat.

## Sammanfattning av testtäckning

| Funktion                  | Testad |
| ------------------------- | ------ |
| Weather API success       | ✔      |
| Activity API success      | ✔      |
| Weather fallback          | ✔      |
| Activity fallback         | ✔      |
| Retry‑logik               | ✔      |
| Circuit Breaker OPEN      | ✔      |
| Reaktiv logik (Mono)      | ✔      |
| MockWebServer integration | ✔      |

# Felhantering (Retry, Fallback, Circuit Breaker)

-   Retry vid timeout/fel
-   Fallback om API:er inte svarar
-   Circuit Breaker öppnar efter upprepade fel

## Autentisering

Applikationen demonstrerar två olika autentiseringsmetoder enligt betygskriteriet för VG.

### 1. Query‑parameter (WeatherAPI & Geoapify)  
Både WeatherAPI och Geoapify kräver att API‑nyckeln skickas som en query‑parameter i URL:en.    
Därför används följande mönster i applikationen:

- \`?key=...\` för WeatherAPI    
- \`?apiKey=...\` för Geoapify

Detta uppfyller den första autentiseringsmetoden.

### 2. Bearer‑token (demonstration via httpbin)  
Eftersom de riktiga API:erna inte använder Bearer‑header, implementeras en separat och fristående  
demonstration av Bearer‑autentisering via \`https://httpbin.org/bearer\`.

En dedikerad service (\`AuthDemoService\`) använder en WebClient med:


Authorization: Bearer DEMO\_TOKEN\_123


En endpoint exponeras för manuell testning:

GET /api/auth-demo

Svaret från httpbin visar att Bearer‑headern skickats korrekt:

```json  
{  
"authenticated": true,  
"token": "DEMO_TOKEN_123"  
}
```
### Bearer‑token test (AuthDemoServiceTest)

Ett separat integrationstest (`AuthDemoServiceTest`) verifierar att Bearer‑headern skickas korrekt.
Testet använder MockWebServer och kontrollerar att:

- Authorization‑header = "Bearer DEMO_TOKEN_123"
- httpbin returnerar `{ "authenticated": true }`

### Stabilitet för httpbin (Bearer‑demo)
https://httpbin.org/bearer är en publik testtjänst och kan periodvis returnera:

* 503 Service Unavailable
*  timeout
*  throttling

Detta beror på belastning hos httpbin och är inte ett fel i projektets implementation.

När tjänsten är uppe returnerar den korrekt:

```json
{
"authenticated": true,
"token": "DEMO_TOKEN_123"
}
```


# Körning

Starta applikationen:

Kod
```bash
mvn spring-boot:run
```
Testa API‑anrop:

http://localhost:8080/api/recommendations?location=malmö

Testa Bearer‑demonstrationen:

http://localhost:8080/api/auth-demo

Testerna körs med:
```bash
mvn test
```
