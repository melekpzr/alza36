# Hatırla

Seçtiğin alanda (ör. mikroservis) her sabah birkaç soru gönderen, bilemediklerini
basitçe anlatan ve **aralıklı tekrar** ile bilgiyi kalıcı hale getiren uygulama.

## Mimari

Modüler monolit (Spring Boot 3.5 + Spring Modulith), iş kuyrukları için RabbitMQ.

```
com.hatirla
├── catalog        sorular ve konular: okuma (QuestionCatalog), durum geçişleri (QuestionLifecycle), üretim kilidi
├── learning       konu seçimi, seviye testi, alan başına günlük set ve ayarlar, cevaplar, SM-2
│   ├── internal   (modül dışından erişilemez)
│   └── web        REST API
├── tutoring       "Bana anlat": basit/derin anlatım, takip soruları, günlük kota
├── curation       kullanıcının kendi alanını istemesi: AI değerlendirir, konu önerir
├── generation     AI soru üretimi ve doğrulama ── RabbitMQ: question.generate, question.verify
├── notification   sabah bildirimleri ── RabbitMQ: notification.send
├── user           kullanıcının saat dilimine göre "bugün"
└── shared         (açık modül) iş kuyruğu, web ortakları, hata tipleri, AI istemcisi
```

### Kod kuralları

- **Tek sorumluluk:** Okuma ile durum değiştirme ayrı sınıflarda (ör. `QuestionCatalog` / `QuestionLifecycle`). Repository'ler tablo grubuna göre bölünmüş.
- **Bağımlılıkları tersine çevir:** Modüller RabbitMQ'yu değil `JobPublisher`'ı, Anthropic'i değil Spring AI `ChatModel`'i bilir. AI'a bağlı parçalar arayüz arkasında (`QuestionGenerator`, `QuestionVerifier`, `Tutor`). AI kapalıyken yerine "boş nesne" uygulaması kurulur.
- **Tek yerde:** Cevap karşılaştırma `AnswerText`, kullanıcı kimliği `CurrentUser`, "bugün" `UserCalendar`, LLM ayarları `ModelSettings`, HTTP hata eşlemesi `ApiExceptionHandler`.
- **Hatalar:** Servisler anlamlı istisna fırlatır (`NotFoundException`, `ConflictException`, `LimitExceededException`, `FeatureUnavailableException`). Controller'lar hata yakalamaz; cevap ProblemDetail biçimindedir, kullanıcı metni `detail` alanındadır.
- **İdempotent işler:** Kuyruk mesajları ve cevaplar tekrar gelebilir. Durum geçişleri eski durumu şart koşar, aynı gün aynı soruya ikinci cevap veritabanı kısıtıyla engellenir.
- **Saf mantık Spring'siz:** SM-2, set karıştırma, yapısal kontrol, körlemesine karşılaştırma, kota ve prompt metinleri düz Java'dır ve birim testlidir.

### Akışlar

**Alan başına sabah bildirimi**
1. Her alanın kendi ayarı var (`field_subscription`): bildirim açık/kapalı, saat, günlük soru sayısı. Kullanıcı bir alandan en az bir konu seçince satır oluşur, son konuyu bırakınca silinir.
2. `NotificationScheduler` 15 dakikada bir, kullanıcının saat diliminde bildirim saati gelen her (kullanıcı, alan) için `notification.send` kuyruğuna iş bırakır. O alanın bugünkü seti tamamlanmışsa göndermez.
3. `NotificationWorker` alanın setini hazırlar ve push gönderir: başlık alanın adı, tıklanınca `#/alan/{id}` açılır. Her alanın etiketi ayrı, iki alanın bildirimi birbirini silmez.

**Kendi alanını isteme (curation)**
1. Kullanıcı bir alan yazar (`POST /api/field-proposals`). Günde 3 istek hakkı var.
2. AI isteği değerlendirir: zararlı ya da eğitimle ilgisizse ret, katalogda varsa mevcut alan, değilse yeni alan ve 6-10 konu. İstek metni prompt'ta veri olarak çitlenir.
3. `FieldDesignCheck` çıktıyı kurallarla denetler (ad uzunluğu, 4-12 farklı konu); AI "yeni" dese de aynı kısa adla bir alan varsa mevcut sayılır.
4. Öneri sunucuda saklanır. Kabulde (`POST /api/field-proposals/{id}/accept`) kullanıcının gönderdiği metin değil saklanan öneri kullanılır; kullanıcı yalnızca önerideki konulardan seçebilir.
5. Yeni alan herkesin kataloğuna girer, kullanıcı konulara abone olur, soru üretimi hemen başlar. Mevcut alan seçildiyse seviye testine yönlendirilir.

**Soru havuzu azalınca (AI üretimi)**
1. `DailySetService` set oluştururken bir konuda görülmemiş soru 10'un altındaysa `QuestionPoolLow` olayını yayınlar.
2. Olay Modulith outbox tablosuna yazılır. `GenerationRequests` konu kilidini alır (30 dakikada en fazla bir istek) ve `question.generate` kuyruğuna iş bırakır.
3. `GenerationWorker` LLM'den 10 soru ister. Mevcut sorular "bunları tekrarlama" diye prompt'a eklenir.
4. **Yapısal kontrol** (`QuestionValidator`, ücretsiz): 4 şık mı, cevap şıklardan biri mi, tekrarlı şık var mı? Geçenlerin şıkları karıştırılır, çünkü LLM'ler doğru cevabı belli konumlara koymaya meyillidir. Sonra `DRAFT` olarak kaydedilir.
5. Her taslak için `question.verify` kuyruğuna ayrı bir iş bırakılır.
6. **Körlemesine doğrulama** (`LlmQuestionVerifier`): Başka bir model soruyu cevabı görmeden çözer. Cevaplar aynıysa ve soru belirsiz değilse `VERIFIED`, değilse `REJECTED` olur. Red nedeni `review_note` sütununa yazılır.
7. Kullanıcıya yalnızca `VERIFIED` sorular gider.

`StaleDraftSweeper` saatte bir takılı kalmış taslakları yeniden kuyruğa koyar. 24 saati aşanları reddeder ki sürekli hata veren bir soru maliyet üretmesin.

**Konu seçimi ve seviye testi**
1. İlk açılışta konu seçimi gelir (`GET /api/fields`, `PUT /api/subscriptions`). Yeni seçilen konular "seviye testi bekliyor" durumunda başlar; soru stoğu azsa üretim hemen istenir.
2. Seviye testi en fazla 10 soru: yer varsa her konuya bir kolay (2) ve bir zor (4), konu çoksa birer orta (3) soru (`PlacementPlan`).
3. Her cevap bir kanıttır: d zorluğunda doğru → seviye ≥ d, yanlış → seviye < d. Kanıtlarla en az çelişen seviye seçilir (`PlacementScorer`). "Bilmiyorum" yanlış sayılır; tahmin seviyeyi bozmasın diye.
4. Test cevapları normal cevap gibi kaydedilir: puanlama tek yerde kalır, görülen sorular tekrar planına girer.
5. Sorusu olmayan konular varsayılan seviyeden (2) başlar. Konudan çıkılınca o konunun tekrarları da gelmez.

**Bana anlat (tutoring)**
1. Kullanıcı soruyu cevapladıktan sonra "Bana basitçe anlat"a basar. Cevaplanmamış soru için anlatım verilmez (409).
2. Anlatım (soru, derinlik, kullanıcının cevabı) anahtarıyla önbellekte aranır; yoksa LLM yazar ve kaydedilir. Yanlış cevap verenlere seçtikleri şıkkın neden cazip ama yanlış olduğu da anlatılır.
3. "Daha derinine in": gerçek sistem örneği, kısa kod/akış, sık yapılan hata.
4. Takip soruları kişiye özeldir, son 20 mesaj bağlam olarak gider. Günlük hak varsayılan 15 (`hatirla.tutoring.daily-follow-ups`). LLM cevabı gelmezse hak harcanmaz.

Her kuyrukta 3 yeniden deneme var. Sonra mesaj `<kuyruk>.dlq` içine düşer.

### Aralıklı tekrar (SM-2)

Doğru cevaplarda aralıklar 1 → 6 → 15 → ... gün diye açılır. Yanlış cevapta soru ertesi gün geri gelir.
Günlük set %40 yeni soru, %60 tekrar olacak şekilde karıştırılır. Bir taraf yetmezse diğeriyle doldurulur.

## Önyüz (frontend/)

React 18 + Vite + TypeScript, PWA olarak kurulur (ana ekrana eklenebilir, service worker push bildirimlerini karşılar).

```bash
cd frontend
npm install
npm run dev         # gerçek backend ile: /api istekleri localhost:8080'e yönlenir
npm run dev:demo    # backend olmadan, örnek sorularla
npm test            # birim testleri
npm run build:demo  # tek dosyalık demo: dist-demo/index.html
```

`src/api/index.ts` hangi modda olduğuna göre gerçek API'yi (`http.ts`) ya da tarayıcı içi örneği (`demo.ts`) seçer.

## Çalıştırma (backend)

Gereksinimler: Java 21, Maven, Docker.

```bash
docker compose up -d                                   # PostgreSQL + RabbitMQ
cd backend
mvn verify                                             # testler + modül sınırı kontrolü
mvn spring-boot:run -Dspring-boot.run.profiles=dev     # demo kullanıcı ve 8 mikroservis sorusu; ilk açılışta konu seçimi
```

RabbitMQ paneli: http://localhost:15672 (guest / guest)

### AI'ı açmak

Varsayılan olarak AI kapalıdır; uygulama yine çalışır, üretim sadece log'a yazar.

```bash
export HATIRLA_CHAT_MODEL=anthropic
export ANTHROPIC_API_KEY=sk-ant-...
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

Model adları `application.yml` içinde `hatirla.ai` altında. Üretici ve doğrulayıcı için
farklı modeller seçmek bilinçli bir tercih: iki model aynı hatayı yapma ihtimali daha düşük.
Kod yalnızca Spring AI'ın `ChatModel` soyutlamasına bağlı; başka sağlayıcıya geçmek için
pom'daki starter'ı değiştirmek yeterli.

Reddedilen soruları incelemek, prompt'ları iyileştirmenin en iyi yolu:

```sql
SELECT prompt, review_note FROM question WHERE status = 'REJECTED' ORDER BY created_at DESC;
```

### Denemek için

```bash
U=00000000-0000-0000-0000-00000000aaaa   # dev profilindeki demo kullanıcı

# Günün seti
curl -s -H "X-User-Id: $U" localhost:8080/api/daily-set

# Cevap gönder (questionId'yi yukarıdaki cevaptan al)
curl -s -H "X-User-Id: $U" -H "Content-Type: application/json" \
  -d '{"questionId":"00000000-0000-0000-0000-0000000d0003","answer":"Doğru"}' \
  localhost:8080/api/answers
```

## Durum

| Bölüm | Durum |
|---|---|
| Veritabanı şeması, demo veri | Hazır |
| SM-2 tekrar algoritması, set karıştırma | Hazır, test edildi |
| Günlük set ve cevap API'si | Hazır |
| RabbitMQ kuyrukları, DLQ, worker'lar | Hazır |
| AI soru üretimi (Spring AI) | Hazır, `HATIRLA_CHAT_MODEL=anthropic` ile açılır |
| Yapısal kontrol + körlemesine AI doğrulama | Hazır. Saf Java kısmı test edildi |
| Web Push gönderimi | Yer tutucu (log yazar) |
| Google ile giriş | Yok. Geçici olarak `X-User-Id` başlığı |
| "Bana anlat": basit/derin anlatım, takip soruları, kota | Hazır (backend + önyüz + demo) |
| Açık uçlu cevapların AI ile puanlanması | Yok |
| React PWA önyüz: soru çözme, açıklama, günün özeti | Hazır |
| Service worker: push gösterme, bildirime tıklayınca uygulamayı açma | Hazır (backend gönderimi bekliyor) |
| Konu seçimi ve seviye testi | Hazır (backend + önyüz + demo) |
| İkinci alan: Çocuk Gelişimi (6 konu, soruları AI üretir) | Hazır |
| Kullanıcının kendi alanını istemesi (AI ile) | Hazır. Demoda yalnızca "Kubernetes" örneği |
| Alan başına günlük set, bildirim saati, açık/kapalı, soru sayısı | Hazır |
| Yayına alma (sunucu) | Yok |
