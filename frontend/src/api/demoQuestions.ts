// The same questions as the backend's dev profile (R__demo_data.sql). Demo content, not UI text.
export interface DemoQuestion {
  id: string
  type: 'MULTIPLE_CHOICE' | 'TRUE_FALSE'
  difficulty: number
  topic: string
  prompt: string
  options: string[]
  correctAnswer: string
  explanation: string
  /** Canned texts for "Explain"; in the real app the AI writes them for the user's answer. */
  tutor: { simple: string; deeper: string }
}

export const DEMO_QUESTIONS: DemoQuestion[] = [
  {
    id: 'd1', type: 'MULTIPLE_CHOICE', difficulty: 1, topic: 'API Gateway',
    prompt: "API Gateway'in temel görevi hangisidir?",
    options: [
      'Servislerin veritabanlarını birleştirmek',
      'İstemci isteklerini tek giriş noktasından ilgili servislere yönlendirmek',
      'Servisler arası mesajları kalıcı olarak saklamak',
      'Kaynak kodunu derleyip dağıtmak',
    ],
    correctAnswer: 'İstemci isteklerini tek giriş noktasından ilgili servislere yönlendirmek',
    explanation: 'API Gateway bir binanın danışma masası gibidir: ziyaretçi her odayı tek tek aramaz, danışmaya gelir ve doğru yere yönlendirilir. Kimlik doğrulama, rate limiting gibi ortak işler de burada yapılır.',
    tutor: {
      simple: 'Özü şu: API Gateway, dışarıdan gelen her isteğin girdiği tek kapıdır.\n\nBir hastaneyi düşün. Hasta her bölümün kapısını tek tek çalmaz; danışmaya gelir, danışma da onu doğru bölüme yollar. Kimlik kontrolü, sıra numarası gibi herkes için aynı olan işler de danışmada bir kez yapılır.\n\nMikroserviste de istemci onlarca servisin adresini bilmez. Tek bir adrese gider; gateway isteği doğru servise iletir, kimlik doğrulama ve istek sınırlama gibi ortak işleri her serviste tekrar yazmak gerekmez.',
      deeper: 'Gerçek bir sistemde gateway genelde Spring Cloud Gateway, Kong ya da bir bulut sağlayıcısının API Gateway hizmetidir. Tipik akış şöyle:\n\n1. Mobil uygulama GET /orders/42 ister.\n2. Gateway token\'ı doğrular, kullanıcı başına dakikada 100 istek sınırını kontrol eder.\n3. Yolu /orders/** kuralına göre sipariş servisine yönlendirir.\n4. Gerekirse cevabı birkaç servisten toplayıp tek cevap yapar (BFF deseni).\n\nSık yapılan hata: gateway\'e iş kuralı koymak. "İndirim hesapla" gibi mantık gateway\'e girerse gateway yeni bir monolite dönüşür ve her değişiklikte tüm trafiği taşıyan parçayı yeniden dağıtmak gerekir.\n\nNe zaman gerekmez: Tek bir istemcinin konuştuğu iki üç servislik küçük bir sistemde, ayrı bir gateway işletmenin yükü getirisinden fazla olabilir.',
    },
  },
  {
    id: 'd2', type: 'MULTIPLE_CHOICE', difficulty: 2, topic: 'Circuit Breaker',
    prompt: 'Circuit Breaker "open" durumundayken ne olur?',
    options: [
      'Tüm çağrılar normal şekilde servise iletilir',
      'Servis otomatik olarak yeniden başlatılır',
      'Çağrılar hedef servise hiç gitmeden hemen hata ya da yedek (fallback) cevapla döner',
      'İstekler kuyruğa alınıp servis düzelince gönderilir',
    ],
    correctAnswer: 'Çağrılar hedef servise hiç gitmeden hemen hata ya da yedek (fallback) cevapla döner',
    explanation: 'Evdeki sigorta gibi düşün: arıza varken sigorta atar ve elektriği keser ki daha büyük hasar olmasın. Open durumunda zaten çökmüş servise yük bindirilmez, çağıran taraf da beklemeden cevap alır.',
    tutor: {
      simple: 'Özü şu: Devre açıkken çağrılar hiç gitmez, hemen hata ya da yedek cevap döner.\n\nEvdeki sigortayı düşün. Bir cihaz kısa devre yapınca sigorta atar ve elektriği keser. Böylece yangın çıkmaz, sen de prizin neden çalışmadığını hemen anlarsın.\n\nCircuit breaker da çöken bir servise art arda istek göndermeyi durdurur. Çöken servise nefes alma fırsatı verilir, çağıran taraf da 30 saniye zaman aşımı beklemek yerine anında cevap alır.',
      deeper: 'Üç durum vardır. Closed: çağrılar normal geçer, hatalar sayılır. Open: hata oranı eşiği aşınca (ör. son 20 çağrının %50\'si) devre açılır, belirli bir süre (ör. 30 saniye) hiçbir çağrı geçmez. Half-open: süre dolunca birkaç deneme çağrısı geçer; başarılıysa devre kapanır, değilse tekrar açılır.\n\nResilience4j ile Spring\'de kabaca şöyle görünür:\n\n@CircuitBreaker(name = "payment", fallbackMethod = "payLater")\npublic Receipt pay(Order o) { return paymentClient.charge(o); }\n\nReceipt payLater(Order o, Throwable t) { return Receipt.pending(o); }\n\nSık yapılan hata: Fallback\'te sessizce sahte başarı döndürmek. Kullanıcı ödemenin alındığını sanar. Yedek cevap dürüst olmalı, örneğin "ödeme sıraya alındı".',
    },
  },
  {
    id: 'd3', type: 'MULTIPLE_CHOICE', difficulty: 3, topic: 'Saga Pattern',
    prompt: "Saga pattern'de bir adım başarısız olursa önceki adımların etkisi nasıl geri alınır?",
    options: [
      "Tüm servisleri kapsayan tek bir veritabanı transaction'ı ile",
      'Mesaj kuyruğu otomatik olarak geri alır',
      'Her adım için tanımlanmış telafi edici (compensating) işlemlerle',
      'Geri alınamaz, manuel müdahale gerekir',
    ],
    correctAnswer: 'Her adım için tanımlanmış telafi edici (compensating) işlemlerle',
    explanation: "Tatil rezervasyonu gibi: uçak bileti alındı, otel dolu çıktı. Bileti \"silemezsin\" ama iptal edip parayı iade edebilirsin. Saga'da her adımın böyle bir iptal karşılığı vardır.",
    tutor: {
      simple: 'Özü şu: Saga\'da her adımın bir "geri al" karşılığı vardır; bir adım başarısız olursa öncekiler bu karşılıklarla telafi edilir.\n\nTatil planı yaptığını düşün: uçak bileti aldın, sonra otel dolu çıktı. Bileti zamanda geri gidip "almamış" olamazsın, ama iptal edip paranı geri alabilirsin.\n\nMikroservislerde tek bir veritabanı transaction\'ı tüm servisleri kapsayamaz. Bu yüzden saga, işi küçük yerel adımlara böler ve hata olursa ters sırayla telafi işlemlerini çalıştırır.',
      deeper: 'Sipariş örneği: 1) Sipariş oluştur (telafi: siparişi iptal et), 2) Ödemeyi al (telafi: iade et), 3) Stok ayır (telafi: stoğu bırak). Stok ayırma başarısız olursa önce iade, sonra sipariş iptali çalışır.\n\nİki yöntem var. Orchestration: bir orkestratör servis adımları sırayla çağırır ve hatada telafileri tetikler; akış tek yerde okunur. Choreography: her servis bir olayı dinleyip kendi adımını yapar ve yeni olay yayınlar; merkez yoktur ama akışı takip etmek zorlaşır.\n\nSık yapılan hata: Telafi işlemlerini idempotent yazmamak. Mesajlar tekrar gelebilir; "iade et" iki kez çalışırsa müşteriye iki kez para dönmemeli. Her adımı bir işlem numarasıyla kaydedip tekrarını yok saymak gerekir.',
    },
  },
  {
    id: 'd4', type: 'TRUE_FALSE', difficulty: 2, topic: 'Olay Güdümlü Mimari',
    prompt: 'Olay güdümlü mimaride olayı yayınlayan servis, o olayı kimlerin dinlediğini bilmek zorundadır.',
    options: ['Doğru', 'Yanlış'],
    correctAnswer: 'Yanlış',
    explanation: 'Radyo yayını gibidir: yayıncı kimin dinlediğini bilmez. Bu gevşek bağlılık sayesinde yeni bir dinleyici eklemek için yayıncıya dokunmak gerekmez.',
    tutor: {
      simple: 'Özü şu: Olayı yayınlayan servis, onu kimin dinlediğini bilmez ve bilmek zorunda değildir.\n\nRadyo yayınını düşün. Radyocu kaç kişinin, kimlerin dinlediğini bilmez. Yeni bir dinleyici radyosunu açtığında radyocunun hiçbir şey yapması gerekmez.\n\nBu yüzden cevap "Yanlış". Sipariş servisi "SiparişOluşturuldu" olayını yayınlar; fatura, kargo ya da yarın eklenecek bir sadakat puanı servisi bu olayı dinleyebilir. Sipariş servisinin koduna dokunmak gerekmez. Buna gevşek bağlılık denir.',
      deeper: "Pratikte olay bir broker'a gider: RabbitMQ'da bir exchange'e, Kafka'da bir topic'e. Dinleyiciler kendi kuyruklarını ya da consumer group'larını bağlar.\n\nBunun bedeli de var. Yayıncı dinleyicileri bilmediği için olayın biçimi bir sözleşmeye dönüşür. Bir alanı silersen haberin olmadan başka bir servisi kırabilirsin. Bu yüzden olaylar sürümlenir ve yeni alanlar eklenirken eskiler bir süre korunur.\n\nSık yapılan hata: Olayı veritabanı kaydından ayrı göndermek. Sipariş kaydedilir ama uygulama tam o anda çökerse olay hiç gitmez. Çözüm outbox deseni: olay da aynı transaction'da bir tabloya yazılır, sonra ayrı bir süreç broker'a iletir. Bu projede Spring Modulith bunu yapıyor.",
    },
  },
  {
    id: 'd5', type: 'MULTIPLE_CHOICE', difficulty: 2, topic: 'Servis Başına Veritabanı',
    prompt: '"Database per service" yaklaşımının temel faydası nedir?',
    options: [
      'Servisler arası JOIN sorguları kolaylaşır',
      'Toplam veritabanı maliyeti her zaman düşer',
      'Veri tutarlılığı otomatik olarak sağlanır',
      'Servisler birbirinden bağımsız geliştirilip ölçeklenir; bir servisin şema değişikliği diğerlerini kırmaz',
    ],
    correctAnswer: 'Servisler birbirinden bağımsız geliştirilip ölçeklenir; bir servisin şema değişikliği diğerlerini kırmaz',
    explanation: 'Her servisin kendi defteri olur ve başkası o deftere doğrudan yazamaz. Bedeli şu: servisler arası tutarlılığı artık saga ve olaylar gibi yöntemlerle sen sağlamak zorundasın.',
    tutor: {
      simple: "Özü şu: Her servis kendi verisinin tek sahibidir; başka bir servis o veriye ancak sahibinin izin verdiği yoldan, yani API'si ya da olaylarıyla ulaşır.\n\nBir apartmanda her dairenin kendi buzdolabı olduğunu düşün. Komşun senin buzdolabını açamaz, ama kapını çalıp süt isteyebilir. Kendi buzdolabını istediğin gibi düzenleyebilirsin; kimsenin alışkanlığını bozmazsın.\n\nBöylece bir servis tablo yapısını değiştirince diğerleri kırılmaz ve her servis kendi hızında geliştirilip ölçeklenir.",
      deeper: 'Ortak veritabanında sipariş servisi müşteri tablosuna doğrudan JOIN yaparsa, müşteri servisi bir sütunun adını değiştirdiğinde sipariş servisi çöker. İki takım fiilen tek bir takıma dönüşür.\n\nServis başına veritabanında veri iki yoldan paylaşılır. Senkron: sipariş servisi müşteri servisinin API\'sini çağırır. Asenkron: müşteri servisi "MüşteriGüncellendi" olayını yayınlar, sipariş servisi ihtiyacı olan alanların yerel kopyasını tutar.\n\nBedeli şu: Servisler arası transaction yoktur, tutarlılık "nihai tutarlılık" olur ve saga gibi desenler gerekir. Raporlama da zorlaşır; genelde olaylarla beslenen ayrı bir okuma veritabanı kurulur.\n\nSık yapılan hata: Mikroservislere geçerken veritabanını en son ayırmak. Ortak veritabanı kaldıkça servisler bağımsız dağıtılamaz.',
    },
  },
]
