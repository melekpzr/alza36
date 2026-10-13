package com.hatirla.curation;

import java.util.UUID;

/**
 * Kabul edilen önerinin sonucu.
 *
 * @param needsPlacement true ise alanın soruları var ve kullanıcı seviye testine yönlendirilmeli;
 *                       yeni oluşturulan alanda sorular henüz üretiliyor, test yapılamaz
 */
public record AcceptedField(UUID fieldId, String name, boolean needsPlacement) {
}
