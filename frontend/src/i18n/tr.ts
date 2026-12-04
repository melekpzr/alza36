/**
 * Every text shown on screen, in Turkish. Components never contain display text; they read it from here
 * through `t` (src/i18n/index.ts). To add a language, create a file of type `Messages` (e.g. en.ts) with the
 * same keys; the compiler reports any key that is missing.
 *
 * Texts that include values are functions, so word order can differ between languages.
 */
export const tr = {
  /** BCP 47 tag: dates, lower-casing, the Google button language and <html lang>. */
  locale: 'tr-TR',
  language: 'tr',

  app: {
    name: 'alza36',
    tagline: 'Her gün birkaç soru, unuttuğun ne varsa geri gelsin.',
    signOut: 'Çıkış',
    navLabel: 'Ekranlar',
    demoNote: 'Bu bir deneme sürümü: sorular örnek, yaptıkların sadece bu sayfa açıkken tutulur.',
    loading: 'Yükleniyor…',
    subscriptionsFailed: 'Konuların yüklenemedi',
  },

  tabs: {
    today: 'Bugün',
    fields: 'Alanlar',
    progress: 'İlerleme',
    profile: 'Profil',
  },

  common: {
    retry: 'Tekrar dene',
    save: 'Kaydet',
    saving: 'Kaydediliyor…',
    continue: 'Devam et',
    cancel: 'Vazgeç',
    settings: 'Ayarlar',
  },

  login: {
    lead:
      'Hatırlamak istediğin alanı sen yazarsın; sorular ona göre hazırlanır. Bilemediklerini en basit hâliyle anlatırız.',
    optionsFailed: 'Giriş açılamadı',
    notConfigured: 'Giriş henüz yapılandırılmamış. Sunucuda GOOGLE_CLIENT_ID ayarlanmalı.',
    signingIn: 'Giriş yapılıyor…',
    google: 'Google ile giriş yap',
    devHint: 'Geliştirici girişi: Google olmadan, yalnızca bu ortamda.',
    email: 'E-posta',
    enter: 'Gir',
    entering: 'Giriliyor…',
  },

  home: {
    title: 'Alanların',
    waiting: (count: number) => `Bugün ${count} soru seni bekliyor`,
    startWith: (field: string) => `${field} ile başla`,
    continueWith: (field: string) => `${field} alanında kaldığın yerden devam et`,
    start: 'Başla',
    continue: 'Devam et',
    allDoneTitle: 'Bugünü bitirdin',
    allDone: 'Yarın yeni soruların seni bekliyor olacak.',
    streak: (days: number) => `${days} günlük seri`,
    noStreak: 'Bugün bir soru cevapla, serin başlasın.',
    keepStreak: 'Serini korumak için bugün bir soru cevapla.',
    weekLabel: 'Son 7 gün',
    dayAnswered: (day: string, answered: number) => `${day}: ${answered} soru`,
    dayEmpty: (day: string) => `${day}: soru yok`,
    loading: 'Alanların yükleniyor…',
    failed: 'Alanların yüklenemedi',
    notStartedToday: 'Bugün henüz başlamadın',
    completedToday: 'Bugün tamamlandı',
    progress: (answered: number, total: number) => `${answered} / ${total} soru`,
    pendingPlacement: (count: number) => `${count} konu seviye testi bekliyor.`,
    startPlacement: 'Teste başla',
    notifyDaily: (time: string) => `Bildirim her gün ${time}`,
    notificationsOff: 'Bildirim kapalı',
    addField: 'Alan ekle',
  },

  field: {
    loading: 'Günün soruları hazırlanıyor…',
    failed: 'Sorular yüklenemedi',
    progress: (answered: number, total: number) => `${total} sorudan ${answered} tanesi cevaplandı`,
    preparingTitle: 'Sorular hazırlanıyor',
    preparing: 'Bu alanın soruları şu an yazılıyor ve kontrol ediliyor. Birkaç dakika sürer; hazır olunca burada kendiliğinden görünecek.',
    notReadyTitle: 'Sorular henüz hazır değil',
    notReady: 'Hazırlık beklenenden uzun sürdü. Biraz sonra tekrar bakabilirsin.',
    outOfCreditsTitle: 'Bu ayın kredisi bitti',
    outOfCredits:
      'Yeni soru hazırlamak için bu ayki yapay zekâ kredin kalmadı. Kredin ay başında yenilenecek; kalan hakkını Profil sayfasından görebilirsin.',
    fewerQuestions: 'Bu ayki kredin bittiği için bugün daha az yeni soru var.',
  },

  question: {
    position: (index: number, total: number) => `Soru ${index} / ${total}`,
    check: 'Cevabı kontrol et',
    checking: 'Kontrol ediliyor…',
    next: 'Sonraki soru',
    summary: 'Özeti gör',
    correct: 'Doğru.',
    wrong: 'Bu sefer olmadı.',
    nextReviewAfterCorrect: (when: string) => `Bu soruyu ${when} tekrar göreceksin. Bildikçe aralık açılacak.`,
    nextReviewAfterWrong: (when: string) => `Bu soru ${when} tekrar gelecek.`,
    flag: 'Bu soruda hata var',
    flagged: 'Bildirildi, inceleyeceğiz',
    flagFailed: 'Bildirilemedi, tekrar dene',
  },

  summary: {
    score: (correct: number, total: number) => `Bugün ${total} soruda ${correct} doğru`,
    allCorrect: 'Hepsini hatırladın. Bu sorular artık daha seyrek gelecek.',
    noneCorrect: 'Bugün zor bir gündü. Bilemediğin sorular yarın tekrar gelecek, ikinci seferde çok daha kolay olur.',
    someCorrect: 'Bildiklerin daha seyrek, bilemediklerin yarın tekrar gelecek. Açıklamalara aşağıdan tekrar bakabilirsin.',
    correctMark: 'Doğru',
    wrongMark: 'Yanlış',
    review: (when: string) => `Tekrar: ${when}`,
    tomorrow: 'Yarın yeni soruların seni bekliyor olacak.',
    fraction: (part: number, whole: number) => `${part} / ${whole}`,
    correctStat: 'doğru',
    streakStat: 'günlük seri',
    remainingStat: 'soru kaldı',
    nextField: (field: string) => `${field} alanına geç`,
    backHome: 'Bugün ekranına dön',
    recapTitle: 'Sorular ve tekrar zamanları',
  },

  progress: {
    title: 'İlerleme',
    loading: 'İlerlemen yükleniyor…',
    failed: 'İlerlemen yüklenemedi',
    streak: 'günlük seri',
    longestStreak: 'en uzun seri',
    answered: 'cevap',
    accuracy: 'doğru oranı',
    percent: (value: number) => `%${value}`,
    noValue: '–',
    weekTitle: 'Son 7 gün',
    dayAnswered: (day: string, answered: number, correct: number) => `${day}: ${answered} soru, ${correct} doğru`,
    fieldsTitle: 'Alanlarda doğru oranı',
    fieldScore: (correct: number, answered: number) => `${answered} cevaptan ${correct} doğru`,
    fieldNoAnswers: 'Henüz cevap yok',
    empty: 'İlk sorularını cevapladığında ilerlemen burada görünecek.',
  },

  profile: {
    title: 'Profil',
    theme: 'Görünüm',
    themes: {
      system: 'Cihaza göre',
      light: 'Açık',
      dark: 'Koyu',
    },
    notifications: 'Bildirimler',
    notificationsLead: 'Her alanın bildirim saatini alanın ayarlarından seçebilirsin.',
    fields: 'Alanlar',
    editTopics: 'Konuları düzenle',
    addField: 'Alan ekle',
    signOut: 'Çıkış yap',
    credits: 'Yapay zekâ kredisi',
    creditsLead:
      'Soru hazırlama, alan önerisi, konu kontrolü ve anlatımlar kredi kullanır. Soru çözmek ve tekrar etmek kredi harcamaz.',
    creditsLoading: 'Kredi bilgisi yükleniyor…',
    creditsFailed: 'Kredi bilgisi yüklenemedi',
    plans: { free: 'Ücretsiz paket' } as Record<string, string>,
    creditsRemaining: (remaining: number) => `${remaining} kredi kaldı`,
    creditsUsed: (used: number, limit: number) => `Bu ay ${limit} krediden ${used} tanesini kullandın`,
    creditsRenew: (date: string) => `Kredin ${date} günü yenilenecek.`,
    creditsEmpty: 'Bu ayki kredin bitti. Tekrar sorularını çözmeye devam edebilirsin.',
  },

  tutor: {
    start: 'Bana basitçe anlat',
    label: 'Anlatım',
    simple: 'Basitçe',
    deeper: 'Biraz daha derin',
    preparing: 'Anlatım hazırlanıyor…',
    goDeeper: 'Daha derinine in',
    you: 'Sen',
    question: 'Takıldığın bir yer var mı?',
    placeholder: 'Örneğin: Half-open durumunda kaç deneme çağrısı yapılır?',
    remaining: (count: number) => `Bugün ${count} soru hakkın kaldı.`,
    noneRemaining: 'Bugünkü soru hakkın doldu.',
    ask: 'Sor',
    answering: 'Cevap yazılıyor…',
  },

  topics: {
    title: 'Konular',
    onboardingTitle: 'Neleri hatırlamak istiyorsun?',
    loading: 'Konular yükleniyor…',
    failed: 'Konular yüklenemedi',
    noFieldsLead:
      'Henüz bir alanın yok. Hatırlamak istediğin alanı yaz, örneğin Kubernetes ya da çocuk gelişimi. Konularını biz önerelim, soruları ona göre hazırlayalım; her gün birkaç tanesi telefonuna gelsin.',
    addFirstField: 'İlk alanını ekle',
    lead:
      'Seçtiğin konulardan her gün birkaç soru gelir. Her alanın bildirimi ayrıdır. Yeni seçtiğin konular için kısa bir seviye testi yaparız.',
    search: 'Alanlarında ve konularında ara',
    missingField: 'Aradığın alan yok mu?',
    addOwnField: 'Kendi alanını ekle',
    noMatch: (query: string) => `“${query}” adında bir alanın ya da konun yok.`,
    addThisField: 'Yeni alan olarak ekle',
    awaitingPlacement: 'Seviye testi bekliyor',
    noneSelected: 'Henüz konu seçmedin',
    selected: (count: number) => `${count} konu seçili`,
  },

  fields: {
    title: 'Alanların',
    loading: 'Alanların yükleniyor…',
    failed: 'Alanların yüklenemedi',
    lead: 'Her alanda hangi konulardan soru geleceğini seçebilir, alanları düzenleyebilirsin.',
    onboardingLead: 'Alanlarından birine dokunup soru gelmesini istediğin konuları seç.',
    addField: 'Yeni alan ekle',
    selected: (selected: number, total: number) => `${total} konudan ${selected} tanesi seçili`,
    noneSelected: 'Konu seçili değil; bu alandan soru gelmiyor',
    awaitingPlacement: (count: number) => `${count} konu seviye testi bekliyor`,
    matchingTopics: (topics: string) => `Eşleşen konular: ${topics}`,
    listSeparator: ', ',
    chooseTopics: 'Konuları seç',
    topicsTitle: (field: string) => `${field} konuları`,
    noneSelectedHint: 'Hiç konu seçmezsen bu alandan soru gelmez',
  },

  newField: {
    title: 'Ne hatırlamak istiyorsun?',
    lead: 'Bir alan yaz; konularını biz önerelim. Örneğin Kubernetes, okul öncesi eğitim ya da muhasebe standartları.',
    label: 'Alan adı',
    placeholder: 'Örneğin: Kubernetes',
    propose: 'Konuları öner',
    proposing: 'Hazırlanıyor…',
    alreadyHave: 'Bu alan sende zaten var:',
    topics: 'Konular',
    addNew: (count: number) => `Alanı ekle (${count} konu)`,
    addExisting: (name: string) => `${name} alanını ekle`,
    adding: 'Ekleniyor…',
    addedTitle: (name: string) => `${name} eklendi`,
    addedLead:
      'Soruları alanı ilk açtığında hazırlamaya başlarız; birkaç dakika sürer. Bildirim saatini alanın ayarlarından seçebilirsin.',
    backToFields: 'Alanlarına dön',
    setNotificationTime: 'Bildirim saatini ayarla',
  },

  fieldSettings: {
    loading: 'Ayarlar yükleniyor…',
    failed: 'Ayarlar yüklenemedi',
    notSelectedTitle: 'Bu alan seçili değil',
    notSelected: 'Alanı Konular ekranından seçebilirsin.',
    lead: 'Bu alanın soruları kendi bildirimiyle, kendi saatinde gelir.',
    notifyDaily: 'Her gün bildirim gönder',
    notifyAt: 'Bildirim saati',
    dailySize: 'Günde kaç soru?',
    appliesTomorrow: 'Değişiklik yarının setinden itibaren geçerli olur.',
    leaveWarning: 'Bu alanın soruları artık gelmez. İlerlemen silinmez; alanı istediğin zaman geri ekleyebilirsin.',
    leave: 'Alandan çık',
    leaving: 'Çıkılıyor…',
    leaveThisField: 'Bu alandan çık',
  },

  fieldEdit: {
    title: (field: string) => `${field} alanını düzenle`,
    loading: 'Alan yükleniyor…',
    failed: 'Alan yüklenemedi',
    notFoundTitle: 'Alan bulunamadı',
    notFound: 'Bu alan silinmiş ya da sana ait değil.',
    lead: 'Bir konuyu alana uyan başka bir konuyla değiştirebilir ya da istemediğin konuları silebilirsin.',
    topics: 'Konular',
    change: 'Değiştir',
    newTopic: (topic: string) => `${topic} yerine hangi konu gelsin?`,
    changeWarning:
      'Yazdığın konunun bu alanla ilgili olup olmadığını kontrol ederiz. Uygunsa eski konunun soruları ve cevap geçmişin silinir, yeni konu için sorular hazırlanır.',
    changeConfirm: 'Konuyu değiştir',
    checking: 'Kontrol ediliyor…',
    changed: 'Konu değişti. Yeni soruları alanı açtığında hazırlamaya başlarız.',
    delete: 'Sil',
    deleting: 'Siliniyor…',
    deleteTopicWarning: (topic: string) =>
      `${topic} konusu, soruları ve bu konudaki cevap geçmişinle birlikte silinir. Bu işlem geri alınamaz.`,
    lastTopic: 'Alanın son konusu silinemez; istersen alanı tümüyle silebilirsin.',
    deleteField: 'Alanı sil',
    deleteFieldLead: 'Alanı artık hiç kullanmayacaksan silebilirsin. Silinen alan alan sınırından da düşer.',
    deleteFieldWarning: (field: string) =>
      `${field}; tüm konuları, soruları ve cevap geçmişinle birlikte kalıcı olarak silinir. Bu işlem geri alınamaz.`,
    deleteFieldConfirm: 'Evet, alanı sil',
    edit: 'Düzenle',
    editField: 'Alanı ve konularını düzenle',
  },

  placement: {
    loading: 'Seviye testi hazırlanıyor…',
    failed: 'Seviye testi yüklenemedi',
    title: 'Kısa bir seviye testi',
    /** Sent as the answer, too; it counts as wrong so guesses do not inflate the level. */
    dontKnow: 'Bilmiyorum',
    intro: (count: number, minutes: number, dontKnow: string) =>
      `${count} soru, yaklaşık ${minutes} dakika. Her konuda nereden başlayacağını bulacağız. Bilmediğin soruda tahmin etme, “${dontKnow}” de; böylece seviyen daha doğru çıkar.`,
    noQuestions: 'Seçtiğin konularda henüz soru yok. Sorular hazırlanınca temel seviyeden başlayacaksın.',
    start: 'Teste başla',
    progress: (current: number, total: number) => `${total} sorudan ${current}. soru`,
    grading: 'Değerlendiriliyor…',
    finish: 'Testi bitir',
    next: 'Sonraki',
    resultsTitle: 'Başlangıç seviyelerin',
    resultsLead: 'Günlük yeni sorular bu seviyelere yakın zorlukta seçilecek. Testteki sorular da tekrar planına eklendi.',
    nothingPending: 'Seviye testi bekleyen konu yok.',
    noQuestionsYet: 'Bu konuda henüz soru yok; hazır olunca bu seviyeden başlayacaksın.',
    toToday: 'Günün sorularına geç',
  },

  levels: {
    names: {
      1: 'Yeni başlıyor',
      2: 'Temel',
      3: 'Orta',
      4: 'İyi',
      5: 'İleri',
    } as Record<number, string>,
    label: (level: number, max: number, name: string) => `Seviye ${level} / ${max}: ${name}`,
  },

  dates: {
    today: 'bugün',
    tomorrow: 'yarın',
    inDays: (days: number) => `${days} gün sonra`,
    inWeeks: (weeks: number) => `${weeks} hafta sonra`,
    inMonths: (months: number) => `${months} ay sonra`,
  },

  push: {
    prompt: 'Günün soruları telefonuna bildirim olarak gelsin; tıklayınca doğrudan sorulara geçersin.',
    turnOn: 'Bildirimleri aç',
    turningOn: 'Açılıyor…',
    failed: 'Bildirimler açılamadı. Biraz sonra tekrar dene.',
    denied: (app: string) =>
      `Bu tarayıcıda bildirim izni engellenmiş. Günün sorularını almak için tarayıcının site ayarlarından ${app}'ya bildirim izni ver.`,
    needsInstall: (app: string) =>
      `iPhone'da bildirim almak için önce uygulamayı ana ekrana ekle: Safari'de Paylaş düğmesine, sonra “Ana Ekrana Ekle”ye dokun. Ardından ${app}'yı ana ekrandan aç.`,
    unavailableInDev:
      'Bildirimler burada denenemiyor: service worker yalnızca derlenmiş sürümde (npm run build && npm run preview) çalışır ve sunucuda VAPID anahtarları ayarlı olmalı.',
    /** Shown when a push arrives without a readable payload. */
    fallbackBody: 'Günün soruları hazır.',
  },

  manifest: {
    description: 'Her gün birkaç soru, unuttuğun ne varsa geri gelsin.',
  },

  demo: {
    followUpReply:
      'Bu deneme sürümünde takip soruları cevaplanmıyor. Gerçek uygulamada AI, sorunu bu sorunun bağlamıyla birlikte cevaplar.',
    onlyKubernetes:
      'Deneme sürümünde yapay zekâ yok; yalnızca "Kubernetes" örneği çalışır. Gerçek uygulamada her istek değerlendirilir.',
  },

  /**
   * Errors. Keys under `codes` match the backend's ErrorMessage names (sent as `code` in ProblemDetail), so the
   * screen shows this file's text instead of the server's. `{}` is filled with the backend's `args`, in order.
   */
  errors: {
    generic: 'Bir şeyler ters gitti. Tekrar dene.',
    network: 'Sunucuya ulaşılamadı. İnternet bağlantını kontrol edip tekrar dene.',
    status: (status: number) => `Sunucu ${status} hatası verdi.`,
    unexpectedResponse: 'Sunucudan beklenmeyen bir cevap geldi. Sayfayı yenileyip tekrar dene.',
    loadSubscriptions: 'Konuların yüklenemedi.',
    loadSignIn: 'Giriş seçenekleri yüklenemedi.',
    loadFields: 'Alanların yüklenemedi.',
    loadQuestions: 'Sorular yüklenemedi.',
    loadTopics: 'Konular yüklenemedi.',
    loadSettings: 'Ayarlar yüklenemedi.',
    loadPlacement: 'Seviye testi yüklenemedi.',
    loadProgress: 'İlerlemen yüklenemedi.',
    codes: {
      CREDITS_EXHAUSTED: 'Bu ayki yapay zekâ kredin bitti. Kredin ay başında yenilenecek.',
      QUESTION_NOT_FOUND: 'Soru bulunamadı.',
      TOPIC_NOT_FOUND: 'Konu bulunamadı.',
      FIELD_NOT_FOUND: 'Alan bulunamadı.',
      SELECTED_FIELD_NOT_FOUND: 'Seçili alan bulunamadı.',
      USER_NOT_FOUND: 'Kullanıcı bulunamadı.',
      SIGN_IN_METHOD_NOT_FOUND: 'Bu giriş yöntemi kullanılamıyor.',
      PENDING_PROPOSAL_NOT_FOUND: 'Öneri bulunamadı.',
      SESSION_REQUIRED: 'Giriş yapılmamış ya da oturumun süresi dolmuş.',
      GOOGLE_SIGN_IN_FAILED: 'Google girişi doğrulanamadı. Tekrar dene.',
      GOOGLE_EMAIL_NOT_VERIFIED: 'Google hesabının e-postası doğrulanmamış.',
      ACCOUNT_EMAIL_MISSING: 'Hesabın e-posta adresi alınamadı.',
      PROPOSAL_REJECTED: 'Reddedilen bir öneri eklenemez.',
      NO_TOPIC_SELECTED: 'En az bir konu seç.',
      PUSH_SERVICE_UNSUPPORTED: 'Bu tarayıcının bildirim servisi desteklenmiyor.',
      EMAIL_LINKED_TO_ANOTHER_GOOGLE_ACCOUNT: 'Bu e-posta başka bir Google hesabına bağlı.',
      ANSWER_BEFORE_EXPLANATION: 'Anlatım için önce soruyu cevapla.',
      LAST_TOPIC: 'Alanın son konusu silinemez. Alanı tümüyle silebilirsin.',
      TOPIC_NAME_TAKEN: 'Bu alanda aynı adda bir konu zaten var.',
      TOPIC_UNRELATED: '“{}” {} alanıyla ilgili görünmüyor. Bu alana uyan bir konu yazmayı dener misin?',
      TOPIC_DUPLICATE: 'Bu konu zaten alanın “{}” konusunun kapsamında. Başka bir konu yazmayı dener misin?',
      TOPIC_UNCLEAR: 'Bundan bir öğrenme konusu çıkaramadık. Konuyu biraz daha açık yazar mısın?',
      TOPIC_CHECK_UNAVAILABLE: 'Konu değiştirmek şu an mümkün değil. Biraz sonra tekrar dene.',
      TOPIC_CHANGE_LIMIT_REACHED: 'Bugünkü konu değiştirme hakkın doldu. Yarın yeniden deneyebilirsin.',
      FIELD_DESIGN_UNAVAILABLE: 'Yeni alan eklemek şu an mümkün değil. Mevcut alanlardan seçebilirsin.',
      GOOGLE_SIGN_IN_DISABLED: 'Google ile giriş yapılandırılmamış.',
      PUSH_DISABLED: 'Bildirimler sunucuda henüz açılmadı.',
      TUTOR_UNAVAILABLE: 'Ayrıntılı anlatım şu an kullanılamıyor. Sorunun kısa açıklamasına yukarıdan bakabilirsin.',
      FOLLOW_UP_LIMIT_REACHED: 'Bugünkü takip sorusu hakkın doldu. Yarın yeniden sorabilirsin.',
      FIELD_LIMIT_REACHED: 'En fazla {} alanın olabilir. Kullanmadığın bir alanı silerek yer açabilirsin.',
      FIELD_REQUEST_LIMIT_REACHED:
        'Bugünkü yeni alan isteği hakkın doldu. Yarın yeniden deneyebilir ya da mevcut alanlardan seçebilirsin.',
      QUESTION_TYPE_NOT_GRADABLE: 'Bu tipteki sorular henüz puanlanamıyor.',
      FIELD_REQUEST_UNCLEAR:
        'Bu istekten bir öğrenme alanı çıkaramadık. Alanın adını biraz daha açık yazmayı dener misin?',
      FIELD_TOO_NARROW: 'Bu alan için yeterli sayıda konu çıkaramadık. Biraz daha geniş bir alan yazmayı dener misin?',
      EXISTING_FIELD_NOT_MATCHED: 'Benzer bir alan bulduk ama eşleştiremedik. Alanın adını farklı yazmayı dener misin?',
      FIELD_REQUEST_LENGTH: 'Alan adı {} ile {} karakter arasında olmalı.',
      TOO_MANY_TOPICS: 'En fazla {} konu seçebilirsin.',
      NOTIFY_TIME_REQUIRED: 'Bildirim saatini seç.',
      INVALID_REQUEST: 'Gönderilen bilgiler geçerli değil. Kontrol edip tekrar dene.',
      INVALID_LINK: 'Bu bağlantı geçersiz.',
    } as Record<string, string>,
  },
}

export type Messages = typeof tr
