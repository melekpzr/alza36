// Backend'deki dev profiliyle (R__demo_data.sql) aynı sorular.
export interface DemoQuestion {
  id: string
  type: 'MULTIPLE_CHOICE' | 'TRUE_FALSE'
  difficulty: number
  topic: string
  prompt: string
  options: string[]
  correctAnswer: string
  explanation: string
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
  },
  {
    id: 'd4', type: 'TRUE_FALSE', difficulty: 2, topic: 'Olay Güdümlü Mimari',
    prompt: 'Olay güdümlü mimaride olayı yayınlayan servis, o olayı kimlerin dinlediğini bilmek zorundadır.',
    options: ['Doğru', 'Yanlış'],
    correctAnswer: 'Yanlış',
    explanation: 'Radyo yayını gibidir: yayıncı kimin dinlediğini bilmez. Bu gevşek bağlılık sayesinde yeni bir dinleyici eklemek için yayıncıya dokunmak gerekmez.',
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
  },
]
