import type { Field } from './types'

// Backend'deki V1 ve V5 migration'larıyla aynı alanlar ve konu kimlikleri.
const t = (n: number) => `00000000-0000-0000-0000-000000000${n}`

export const DEMO_FIELDS: Field[] = [
  {
    id: '00000000-0000-0000-0000-000000000001', slug: 'microservices', name: 'Mikroservis Mimarisi',
    description: 'Servisleri bağımsız geliştirip ölçeklemenin desenleri: gateway, saga, circuit breaker ve diğerleri.',
    topics: [
      { id: t(101), slug: 'api-gateway', name: 'API Gateway' },
      { id: t(102), slug: 'circuit-breaker', name: 'Circuit Breaker' },
      { id: t(105), slug: 'event-driven', name: 'Olay Güdümlü Mimari' },
      { id: t(103), slug: 'saga', name: 'Saga Pattern' },
      { id: t(106), slug: 'data-management', name: 'Servis Başına Veritabanı' },
      { id: t(104), slug: 'service-discovery', name: 'Service Discovery' },
    ],
  },
  {
    id: '00000000-0000-0000-0000-000000000002', slug: 'cocuk-gelisimi', name: 'Çocuk Gelişimi',
    description: 'Çocukların bilişsel, dil, sosyal-duygusal ve motor gelişimini açıklayan temel kuramlar.',
    topics: [
      { id: t(205), slug: 'baglanma', name: 'Bağlanma Kuramı' },
      { id: t(201), slug: 'bilissel-gelisim', name: 'Bilişsel Gelişim (Piaget)' },
      { id: t(202), slug: 'dil-gelisimi', name: 'Dil Gelişimi' },
      { id: t(204), slug: 'motor-gelisim', name: 'Motor Gelişim' },
      { id: t(203), slug: 'sosyal-duygusal', name: 'Sosyal-Duygusal Gelişim' },
      { id: t(206), slug: 'yakinsal-gelisim', name: 'Yakınsal Gelişim Alanı (Vygotsky)' },
    ],
  },
]

/** Demo'da günlük örnek soruların ait olduğu alan. */
export const DEMO_QUESTIONS_FIELD = '00000000-0000-0000-0000-000000000001'

/**
 * Demo'da AI yok: "Kubernetes" isteği için hazır bir öneri gösterilir. Gerçek uygulamada AI her
 * isteği değerlendirir, uygunsuz istekleri reddeder, mevcut alanları tanır.
 */
export const DEMO_KUBERNETES = {
  name: 'Kubernetes',
  description: 'Konteynerleştirilmiş uygulamaları dağıtmak, ölçeklemek ve yönetmek için kullanılan orkestrasyon platformu.',
  topics: [
    'Pod ve Container',
    'Deployment ve ReplicaSet',
    'Service ve Ağ',
    'Ingress',
    'ConfigMap ve Secret',
    'Kalıcı Depolama',
    'Probe ve Sağlık Kontrolü',
    'Otomatik Ölçekleme',
  ],
}

/** Demo açıldığında seçili konular: günlük örnek soruların konuları. */
export const DEMO_INITIAL_TOPICS = [t(101), t(102), t(103), t(105), t(106)]

export interface DemoPlacementQuestion {
  id: string
  topicId: string
  difficulty: number
  prompt: string
  options: string[]
  correctAnswer: string
}

/** Demo'da seviye testi yalnızca bu iki konu için soru içerir; diğer konular varsayılan seviyeden başlar. */
export const DEMO_PLACEMENT_QUESTIONS: DemoPlacementQuestion[] = [
  {
    id: 'p-sd-2', topicId: t(104), difficulty: 2,
    prompt: "Service registry'de ne tutulur?",
    options: [
      'Servislerin kaynak kodu',
      'Çalışan servis örneklerinin adresleri ve sağlık durumları',
      'Kullanıcı oturumları',
      'Veritabanı yedekleri',
    ],
    correctAnswer: 'Çalışan servis örneklerinin adresleri ve sağlık durumları',
  },
  {
    id: 'p-sd-4', topicId: t(104), difficulty: 4,
    prompt: "Bir servis örneği çöktü ama registry'deki kaydı silinmedi. Bunu en iyi ne önler?",
    options: [
      "Registry'yi her gece yeniden başlatmak",
      'İstemcilerin adresleri koda sabit yazması',
      'Örneklerin düzenli heartbeat göndermesi, gelmeyince kaydın süre aşımıyla düşürülmesi',
      'Aynı servisten daha fazla örnek çalıştırmak',
    ],
    correctAnswer: 'Örneklerin düzenli heartbeat göndermesi, gelmeyince kaydın süre aşımıyla düşürülmesi',
  },
  {
    id: 'p-pi-2', topicId: t(201), difficulty: 2,
    prompt: "Piaget'ye göre nesne kalıcılığı duyu-motor dönemde kazanılır.",
    options: ['Doğru', 'Yanlış'],
    correctAnswer: 'Doğru',
  },
  {
    id: 'p-pi-4', topicId: t(201), difficulty: 4,
    prompt: 'Somut işlemler dönemindeki bir çocuk aşağıdakilerden hangisinde en çok zorlanır?',
    options: [
      'Bardaktaki suyun başka şekilli bir bardağa dökülünce azalmadığını anlamak',
      'Çubukları boylarına göre sıralamak',
      'Hiç yaşamadığı varsayımsal bir durum üzerine soyut akıl yürütmek',
      'Nesneleri ortak özelliklerine göre gruplamak',
    ],
    correctAnswer: 'Hiç yaşamadığı varsayımsal bir durum üzerine soyut akıl yürütmek',
  },
]
