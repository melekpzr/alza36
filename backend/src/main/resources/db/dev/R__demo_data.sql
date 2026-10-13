-- Sadece dev profili. Tekrarlanabilir (R__) migration: içerik değişince yeniden çalışır, bu yüzden idempotent.
-- Demo kullanıcı: 00000000-0000-0000-0000-00000000aaaa
INSERT INTO app_user (id, email, display_name) VALUES
    ('00000000-0000-0000-0000-00000000aaaa', 'demo@hatirla.local', 'Demo')
ON CONFLICT DO NOTHING;

INSERT INTO topic_subscription (user_id, topic_id, level)
SELECT '00000000-0000-0000-0000-00000000aaaa', id, 2 FROM topic
ON CONFLICT DO NOTHING;

INSERT INTO question (id, topic_id, type, difficulty, prompt, options, correct_answer, explanation, status) VALUES
('00000000-0000-0000-0000-0000000d0001', '00000000-0000-0000-0000-000000000101', 'MULTIPLE_CHOICE', 1,
 'API Gateway''in temel görevi hangisidir?',
 '["İstemci isteklerini tek giriş noktasından ilgili servislere yönlendirmek", "Servislerin veritabanlarını birleştirmek", "Servisler arası mesajları kalıcı olarak saklamak", "Kaynak kodunu derleyip dağıtmak"]',
 'İstemci isteklerini tek giriş noktasından ilgili servislere yönlendirmek',
 'API Gateway bir binanın danışma masası gibidir: ziyaretçi her odayı tek tek aramaz, danışmaya gelir ve doğru yere yönlendirilir. Kimlik doğrulama, rate limiting gibi ortak işler de burada yapılır.',
 'VERIFIED'),
('00000000-0000-0000-0000-0000000d0002', '00000000-0000-0000-0000-000000000102', 'MULTIPLE_CHOICE', 2,
 'Circuit Breaker "open" durumundayken ne olur?',
 '["Çağrılar hedef servise hiç gitmeden hemen hata ya da yedek (fallback) cevapla döner", "Tüm çağrılar normal şekilde servise iletilir", "Servis otomatik olarak yeniden başlatılır", "İstekler kuyruğa alınıp servis düzelince gönderilir"]',
 'Çağrılar hedef servise hiç gitmeden hemen hata ya da yedek (fallback) cevapla döner',
 'Evdeki sigorta gibi düşün: arıza varken sigorta atar ve elektriği keser ki daha büyük hasar olmasın. Open durumunda zaten çökmüş servise yük bindirilmez, çağıran taraf da beklemeden cevap alır.',
 'VERIFIED'),
('00000000-0000-0000-0000-0000000d0003', '00000000-0000-0000-0000-000000000102', 'TRUE_FALSE', 2,
 'Half-open durumunda Circuit Breaker, servisin düzelip düzelmediğini anlamak için sınırlı sayıda deneme çağrısına izin verir.',
 '["Doğru", "Yanlış"]', 'Doğru',
 'Bekleme süresi dolunca devre yarı açılır ve birkaç deneme çağrısı geçer. Başarılı olurlarsa devre kapanır (normal akış), başarısız olurlarsa tekrar açılır.',
 'VERIFIED'),
('00000000-0000-0000-0000-0000000d0004', '00000000-0000-0000-0000-000000000103', 'MULTIPLE_CHOICE', 3,
 'Saga pattern''de bir adım başarısız olursa önceki adımların etkisi nasıl geri alınır?',
 '["Her adım için tanımlanmış telafi edici (compensating) işlemlerle", "Tüm servisleri kapsayan tek bir veritabanı transaction''ı ile", "Mesaj kuyruğu otomatik olarak geri alır", "Geri alınamaz, manuel müdahale gerekir"]',
 'Her adım için tanımlanmış telafi edici (compensating) işlemlerle',
 'Tatil rezervasyonu gibi: uçak bileti alındı, otel dolu çıktı. Bileti "silemezsin" ama iptal edip parayı iade edebilirsin. Saga''da her adımın böyle bir iptal karşılığı vardır.',
 'VERIFIED'),
('00000000-0000-0000-0000-0000000d0005', '00000000-0000-0000-0000-000000000103', 'TRUE_FALSE', 3,
 'Choreography tabanlı saga''da adımları merkezi bir orkestratör servis yönetir.',
 '["Doğru", "Yanlış"]', 'Yanlış',
 'Choreography''de merkez yoktur; her servis olayları dinleyip kendi adımını yapar, dans eden bir grup gibi. Merkezi yöneticinin olduğu yaklaşımın adı orchestration''dır.',
 'VERIFIED'),
('00000000-0000-0000-0000-0000000d0006', '00000000-0000-0000-0000-000000000104', 'MULTIPLE_CHOICE', 2,
 'Service discovery hangi sorunu çözer?',
 '["Sürekli değişen servis örneklerinin (instance) adreslerini bulmayı", "Servislerin kodunu sürümlemeyi", "Kullanıcı şifrelerini saklamayı", "Log''ları tek yerde toplamayı"]',
 'Sürekli değişen servis örneklerinin (instance) adreslerini bulmayı',
 'Bulutta servisler sürekli açılıp kapanır, IP adresleri değişir. Service discovery bir telefon rehberi gibidir: servis adını sorarsın, o an çalışan örneklerin adresini verir.',
 'VERIFIED'),
('00000000-0000-0000-0000-0000000d0007', '00000000-0000-0000-0000-000000000106', 'MULTIPLE_CHOICE', 2,
 '"Database per service" yaklaşımının temel faydası nedir?',
 '["Servisler birbirinden bağımsız geliştirilip ölçeklenir; bir servisin şema değişikliği diğerlerini kırmaz", "Servisler arası JOIN sorguları kolaylaşır", "Toplam veritabanı maliyeti her zaman düşer", "Veri tutarlılığı otomatik olarak sağlanır"]',
 'Servisler birbirinden bağımsız geliştirilip ölçeklenir; bir servisin şema değişikliği diğerlerini kırmaz',
 'Her servisin kendi defteri olur ve başkası o deftere doğrudan yazamaz. Bedeli şu: servisler arası tutarlılığı artık saga ve olaylar gibi yöntemlerle sen sağlamak zorundasın.',
 'VERIFIED'),
('00000000-0000-0000-0000-0000000d0008', '00000000-0000-0000-0000-000000000105', 'TRUE_FALSE', 1,
 'Olay güdümlü mimaride olayı yayınlayan servis, o olayı kimlerin dinlediğini bilmek zorundadır.',
 '["Doğru", "Yanlış"]', 'Yanlış',
 'Radyo yayını gibidir: yayıncı kimin dinlediğini bilmez. Bu gevşek bağlılık sayesinde yeni bir dinleyici eklemek için yayıncıya dokunmak gerekmez.',
 'VERIFIED')
ON CONFLICT (id) DO NOTHING;
