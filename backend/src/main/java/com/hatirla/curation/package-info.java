/**
 * Kullanıcının kendi alanını istemesi.
 *
 * <p>Akış: kullanıcı bir alan adı yazar → AI isteği değerlendirir (yeni / zaten var / ret) ve yeni
 * ise 6-10 konu önerir → öneri sunucuda saklanır → kullanıcı istemediği konuları çıkarıp onaylar →
 * alan herkesin kataloğuna eklenir, kullanıcı konulara abone olur, soru üretimi hemen başlar.
 *
 * <p>Onaylanan içerik kullanıcının gönderdiği metin değil, saklanan AI önerisidir; böylece
 * denetimden geçmemiş konu adı kataloğa giremez.
 */
package com.hatirla.curation;
