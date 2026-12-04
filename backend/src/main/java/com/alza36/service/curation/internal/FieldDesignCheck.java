package com.alza36.service.curation.internal;

import com.alza36.model.curation.FieldDesign;
import com.alza36.model.curation.FieldProposal.Status;
import com.alza36.service.catalog.Slugs;
import com.alza36.shared.message.ErrorMessage;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Checks the AI output against the rules. Plain Java. If it does not comply, the user gets a clear rejection;
 * a broken proposal never reaches the catalog.
 */
public final class FieldDesignCheck {

    private static final int MIN_TOPICS = 4;
    static final int MAX_TOPICS = 12;
    private static final int MIN_NAME = 2;
    private static final int MAX_NAME = 60;
    private static final int MAX_DESCRIPTION = 200;
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");
    private static final String SPACE = " ";
    private static final String EMPTY = "";

    private FieldDesignCheck() {}

    public static FieldDesign check(FieldDesign design) {
        if (design == null || design.verdict() == null) {
            return FieldDesign.rejected(unclear());
        }
        return switch (design.verdict()) {
            case REJECTED -> FieldDesign.rejected(isBlank(design.reason()) ? unclear() : design.reason().trim());
            case EXISTING -> isBlank(design.existingField())
                    ? FieldDesign.rejected(unclear())
                    : new FieldDesign(Status.EXISTING, null, null, List.of(), design.existingField().trim(), null);
            case NEW -> checkNew(design);
        };
    }

    private static FieldDesign checkNew(FieldDesign d) {
        String name = trim(d.name());
        if (name.length() < MIN_NAME || name.length() > MAX_NAME || Slugs.of(name).isEmpty()) {
            return FieldDesign.rejected(unclear());
        }
        List<String> topics = distinctTopics(d.topics());
        if (topics.size() < MIN_TOPICS) {
            return FieldDesign.rejected(ErrorMessage.FIELD_TOO_NARROW.format());
        }
        String description = trim(d.description());
        if (description.length() > MAX_DESCRIPTION) {
            description = description.substring(0, MAX_DESCRIPTION).trim();
        }
        return new FieldDesign(Status.NEW, name, description, topics.subList(0, Math.min(topics.size(), MAX_TOPICS)),
                null, null);
    }

    /** Drops blank and overly long topics; of topics with the same slug, keeps the first. */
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
        return s == null ? EMPTY : WHITESPACE.matcher(s.trim()).replaceAll(SPACE);
    }

    private static String unclear() {
        return ErrorMessage.FIELD_REQUEST_UNCLEAR.format();
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
