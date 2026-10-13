# Hatırla

Seçtiğin alanda (ör. mikroservis) her sabah birkaç soru gönderen, bilemediklerini
basitçe anlatan ve **aralıklı tekrar** ile bilgiyi kalıcı hale getiren uygulama.

## Mimari

Modüler monolit (Spring Boot 3.5 + Spring Modulith), iş kuyrukları için RabbitMQ.

```
com.hatirla
├── catalog        alanlar, konular, soru havuzu
├── learning       günlük set, cevaplar, SM-2 aralıklı tekrar
│   ├── internal   (modül dışından erişilemez)
│   └── web        REST API
├── generation     AI soru üretimi ve doğrulama ── RabbitMQ: question.generate, question.verify
├── notification   sabah bildirimleri ── RabbitMQ: notification.send
└── shared         RabbitMQ topolojisi (exchange, kuyruklar, DLQ)
```

### Akışlar

**Sabah bildirimi**
1. `NotificationScheduler` 15 dakikada bir, kendi saat diliminde bildirim saati gelen kullanıcıları bulur.
2. Her kullanıcı için `notification.send` kuyruğuna bir iş bırakır.
3. `NotificationWorker` günün setini hazırlar (idempotent) ve push gönderir.

**Soru havuzu azalınca (AI üretimi)**
1. `DailySetService` set oluştururken bir konuda görülmemiş soru 10'un altındaysa `QuestionPoolLow` olayını yayınlar.
2. Olay Modulith outbox tablosuna yazılır. `GenerationRequests` konu kilidini alır (30 dakikada en fazla bir istek) ve `question.generate` kuyruğuna iş bırakır.
3. `GenerationWorker` LLM'den 10 soru ister. Mevcut sorular "bunları tekrarlama" diye prompt'a eklenir.
4. **Yapısal kontrol** (`QuestionValidator`, ücretsiz): 4 şık mı, cevap şıklardan biri mi, tekrarlı şık var mı? Geçenlerin şıkları karıştırılır, çünkü LLM'ler doğru cevabı belli konumlara koymaya meyillidir. Sonra `DRAFT` olarak kaydedilir.
5. Her taslak için `question.verify` kuyruğuna ayrı bir iş bırakılır.
6. **Körlemesine doğrulama** (`LlmQuestionVerifier`): Başka bir model soruyu cevabı görmeden çözer. Cevaplar aynıysa ve soru belirsiz değilse `VERIFIED`, değilse `REJECTED` olur. Red nedeni `review_note` sütununa yazılır.
7. Kullanıcıya yalnızca `VERIFIED` sorular gider.

`StaleDraftSweeper` saatte bir takılı kalmış taslakları yeniden kuyruğa koyar. 24 saati aşanları reddeder ki sürekli hata veren bir soru maliyet üretmesin.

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
npm test            # tarih yardımcılarının testleri
npm run build:demo  # tek dosyalık demo: dist-demo/index.html
```

`src/api/index.ts` hangi modda olduğuna göre gerçek API'yi (`http.ts`) ya da tarayıcı içi örneği (`demo.ts`) seçer.

## Çalıştırma (backend)

Gereksinimler: Java 21, Maven, Docker.

```bash
docker compose up -d                                   # PostgreSQL + RabbitMQ
cd backend
mvn verify                                             # testler + modül sınırı kontrolü
mvn spring-boot:run -Dspring-boot.run.profiles=dev     # örnek kullanıcı ve 8 soru ile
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
| "Anlat" butonu (basit anlatım + takip sorusu) | Yok |
| Açık uçlu cevapların AI ile puanlanması | Yok |
| React PWA önyüz: soru çözme, açıklama, günün özeti | Hazır |
| Service worker: push gösterme, bildirime tıklayınca uygulamayı açma | Hazır (backend gönderimi bekliyor) |
| Konu seçimi ve seviye testi ekranı | Yok |
| Yayına alma (sunucu) | Yok |
