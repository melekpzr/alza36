package com.hatirla.learning;

import com.hatirla.catalog.TopicDirectory;
import com.hatirla.learning.internal.FieldSubscriptionRepository;
import com.hatirla.learning.internal.PlacementScorer;
import com.hatirla.learning.internal.StockMonitor;
import com.hatirla.learning.internal.SubscriptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Kullanıcının hangi konulardan soru alacağı. */
@Service
public class SubscriptionService {

    private final SubscriptionRepository subscriptions;
    private final FieldSubscriptionRepository fieldSubscriptions;
    private final TopicDirectory directory;
    private final StockMonitor stock;

    SubscriptionService(SubscriptionRepository subscriptions, FieldSubscriptionRepository fieldSubscriptions,
                        TopicDirectory directory, StockMonitor stock) {
        this.subscriptions = subscriptions;
        this.fieldSubscriptions = fieldSubscriptions;
        this.directory = directory;
        this.stock = stock;
    }

    public List<TopicSubscription> list(UUID userId) {
        return subscriptions.all(userId).stream()
                .map(row -> new TopicSubscription(row.topicId(), row.level(), row.placed()))
                .toList();
    }

    /**
     * Seçimi verilen konularla eşitler. Bilinmeyen konu kimlikleri yok sayılır. Yeni konular
     * seviye testi bekler; soru stoğu azsa üretim hemen istenir ki ilk sorular hazır olsun.
     */
    @Transactional
    public List<TopicSubscription> replace(UUID userId, Collection<UUID> topicIds) {
        subscriptions.replace(userId, directory.existing(topicIds), PlacementScorer.DEFAULT_LEVEL);
        return afterChange(userId);
    }

    /** Konuları mevcut seçime ekler; seviye testi bekleyecekler. */
    @Transactional
    public List<TopicSubscription> addForPlacement(UUID userId, Collection<UUID> topicIds) {
        subscriptions.add(userId, directory.existing(topicIds), PlacementScorer.DEFAULT_LEVEL, false);
        return afterChange(userId);
    }

    /**
     * Konuları mevcut seçime ekler. Henüz sorusu olmayan, yeni oluşturulmuş bir alan için
     * kullanılır: seviye testi yapılamayacağı için konular varsayılan seviyeyle yerleşmiş sayılır.
     */
    @Transactional
    public List<TopicSubscription> addWithoutPlacement(UUID userId, Collection<UUID> topicIds) {
        subscriptions.add(userId, directory.existing(topicIds), PlacementScorer.DEFAULT_LEVEL, true);
        return afterChange(userId);
    }

    /** Alan ayarlarını konu seçimiyle eşitler ve soru stoğu azalan konular için üretim ister. */
    private List<TopicSubscription> afterChange(UUID userId) {
        fieldSubscriptions.syncWithTopics(userId);
        stock.requestWhereLow(userId);
        return list(userId);
    }
}
