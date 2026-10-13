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
├── generation     AI soru üretimi  ── RabbitMQ: question.generate
├── notification   sabah bildirimleri ── RabbitMQ: notification.send
└── shared         RabbitMQ topolojisi (exchange, kuyruklar, DLQ)
```

### Akışlar

**Sabah bildirimi**
1. `NotificationScheduler` 15 dakikada bir, kendi saat diliminde bildirim saati gelen kullanıcıları bulur.
2. Her kullanıcı için `notification.send` kuyruğuna bir iş bırakır.
3. `NotificationWorker` günün setini hazırlar (idempotent) ve push gönderir.

**Soru havuzu azalınca**
1. `DailySetService` set oluştururken bir konuda görülmemiş soru 10'un altındaysa `QuestionPoolLow` olayını yayınlar.
2. Olay Modulith outbox tablosuna (`event_publication`) yazılır. Commit sonrası `GenerationRequests` onu `question.generate` kuyruğuna taşır.
3. `GenerationWorker` LLM'den soru üretir, `DRAFT` olarak kaydeder. Doğrulanmadan kullanıcıya gitmez.

Her kuyrukta 3 yeniden deneme var. Sonra mesaj `<kuyruk>.dlq` içine düşer.

### Aralıklı tekrar (SM-2)

Doğru cevaplarda aralıklar 1 → 6 → 15 → ... gün diye açılır. Yanlış cevapta soru ertesi gün geri gelir.
Günlük set %40 yeni soru, %60 tekrar olacak şekilde karıştırılır. Bir taraf yetmezse diğeriyle doldurulur.

## Çalıştırma

Gereksinimler: Java 21, Maven, Docker.

```bash
docker compose up -d                                   # PostgreSQL + RabbitMQ
cd backend
mvn verify                                             # testler + modül sınırı kontrolü
mvn spring-boot:run -Dspring-boot.run.profiles=dev     # örnek kullanıcı ve 8 soru ile
```

RabbitMQ paneli: http://localhost:15672 (guest / guest)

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
| AI soru üretimi | Yer tutucu (log yazar) |
| Web Push gönderimi | Yer tutucu (log yazar) |
| Google ile giriş | Yok. Geçici olarak `X-User-Id` başlığı |
| Açık uçlu cevapların AI ile puanlanması | Yok |
| React PWA önyüz | Yok |
