package com.hatirla.curation.internal;

import com.hatirla.catalog.Slugs;
import com.hatirla.curation.FieldProposal.Status;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * AI çıktısının kurallara uygunluğu. Saf Java. Uygun değilse kullanıcıya anlaşılır bir
 * ret döner; bozuk bir öneri asla kataloğa giremez.
 */
public final class FieldDesignCheck {

    static final int MIN_TOPICS = 4;
    static final int MAX_TOPICS = 12;
    static final int MAX_NAME = 60;
    static final int MAX_DESCRIPTION = 200;
    static final String DEFAULT_REJECTION = "Bu istekten bir öğrenme alanı çıkaramadık. Alanın adını biraz daha açık yazmayı dener misin?";

    private FieldDesignCheck() {}

    public static FieldDesign check(FieldDesign design) {
        if (design == null || design.verdict() == null) {
            return FieldDesign.rejected(DEFAULT_REJECTION);
        }
        return switch (design.verdict()) {
            case REJECTED -> FieldDesign.rejected(isBlank(design.reason()) ? DEFAULT_REJECTION : design.reason().trim());
            case EXISTING -> isBlank(design.existingField())
                    ? FieldDesign.rejected(DEFAULT_REJECTION)
                    : new FieldDesign(Status.EXISTING, null, null, List.of(), design.existingField().trim(), null);
            case NEW -> checkNew(design);
        };
    }

    private static FieldDesign checkNew(FieldDesign d) {
        String name = trim(d.name());
        if (name.length() < 2 || name.length() > MAX_NAME || Slugs.of(name).isEmpty()) {
            return FieldDesign.rejected(DEFAULT_REJECTION);
        }
        List<String> topics = distinctTopics(d.topics());
        if (topics.size() < MIN_TOPICS) {
            return FieldDesign.rejected("Bu alan için yeterli sayıda konu çıkaramadık. Biraz daha geniş bir alan yazmayı dener misin?");
        }
        String description = trim(d.description());
        if (description.length() > MAX_DESCRIPTION) {
            description = description.substring(0, MAX_DESCRIPTION).trim();
        }
        return new FieldDesign(Status.NEW, name, description, topics.subList(0, Math.min(topics.size(), MAX_TOPICS)),
                null, null);
    }

    /** Boşları ve çok uzunları atar; kısa adı aynı olan konulardan ilkini tutar. */
    private static List<String> distinctTopics(List<String> raw) {
        List<String> topics = new ArrayList<>();
        Set<String> slugs = new HashSet<>();
        for (String topic : raw == null ? List.<String>of() : raw) {
            String t = trim(topic);
            String slug = Slugs.of(t);
            if (!slug.isEmpty() && t.length() <= MAX_NAME && slugs.add(slug)) {
                topics.add(t);
            }
        }
        return topics;
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim().replaceAll("\\s+", " ");
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
