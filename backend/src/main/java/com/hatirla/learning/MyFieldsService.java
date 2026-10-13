package com.hatirla.learning;

import com.hatirla.learning.internal.FieldSubscriptionRepository;
import com.hatirla.learning.internal.FieldSubscriptionRepository.Overview;
import com.hatirla.shared.error.NotFoundException;
import com.hatirla.user.UserCalendar;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** Kullanıcının alanları: ana ekran özeti ve alan başına ayarlar. */
@Service
public class MyFieldsService {

    private final FieldSubscriptionRepository fields;
    private final UserCalendar calendar;

    MyFieldsService(FieldSubscriptionRepository fields, UserCalendar calendar) {
        this.fields = fields;
        this.calendar = calendar;
    }

    public List<MyField> list(UUID userId) {
        return fields.overview(userId, calendar.today(userId)).stream()
                .map(MyFieldsService::toMyField)
                .toList();
    }

    @Transactional
    public MyField updateSettings(UUID userId, UUID fieldId, FieldSettings settings) {
        if (!fields.updateSettings(userId, fieldId, settings)) {
            throw new NotFoundException("Seçili alan", fieldId);
        }
        return list(userId).stream()
                .filter(f -> f.fieldId().equals(fieldId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Seçili alan", fieldId));
    }

    private static MyField toMyField(Overview o) {
        MyField.TodayProgress today = o.todayTotal() == 0 ? null
                : new MyField.TodayProgress(o.todayTotal(), o.todayAnswered());
        return new MyField(o.fieldId(), o.name(), o.description(), o.topicCount(), o.settings(), today);
    }
}
