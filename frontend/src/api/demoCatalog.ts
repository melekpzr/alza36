import type { Field } from './types'

// The same fields and topic ids as the backend's V1 and V5 migrations.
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

/** The field the daily sample questions belong to in the demo. */
export const DEMO_QUESTIONS_FIELD = '00000000-0000-0000-0000-000000000001'

/**
 * The demo has no AI: a canned proposal is shown for the "Kubernetes" request. In the real app the AI assesses
 * every request, rejects unsuitable ones and recognises existing fields.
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

/** Topics selected when the demo opens: the topics of the daily sample questions. */
export const DEMO_INITIAL_TOPICS = [t(101), t(102), t(103), t(105), t(106)]

export interface DemoPlacementQuestion {
  id: string
  topicId: string
  difficulty: number
  prompt: string
  options: string[]
  correctAnswer: string
}

/** In the demo the placement quiz only has questions for these two topics; the others start at the default level. */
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

/** Answers on earlier days, so the progress screen has a streak to show. daysAgo 1 is yesterday. */
export const DEMO_HISTORY = [
  { daysAgo: 1, answered: 5, correct: 4 },
  { daysAgo: 2, answered: 5, correct: 3 },
  { daysAgo: 3, answered: 4, correct: 4 },
  { daysAgo: 4, answered: 5, correct: 2 },
  { daysAgo: 5, answered: 5, correct: 4 },
  { daysAgo: 8, answered: 3, correct: 3 },
]
