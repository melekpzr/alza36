package com.alza36.service.learning;

import com.alza36.model.learning.FieldSettings;
import com.alza36.model.learning.MyField;
import com.alza36.service.learning.internal.FieldSubscriptionRepository;
import com.alza36.service.learning.internal.FieldSubscriptionRepository.Overview;
import com.alza36.service.user.UserCalendar;
import com.alza36.shared.error.NotFoundException;
import com.alza36.shared.message.ErrorMessage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** The user's fields: the home screen summary and per-field settings. */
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
            throw new NotFoundException(ErrorMessage.SELECTED_FIELD_NOT_FOUND, fieldId);
        }
        return fields.overview(userId, fieldId, calendar.today(userId))
                .map(MyFieldsService::toMyField)
                .orElseThrow(() -> new NotFoundException(ErrorMessage.SELECTED_FIELD_NOT_FOUND, fieldId));
    }

    private static MyField toMyField(Overview o) {
        MyField.TodayProgress today = o.todayTotal() == 0 ? null
                : new MyField.TodayProgress(o.todayTotal(), o.todayAnswered());
        return new MyField(o.fieldId(), o.name(), o.description(), o.topicCount(), o.settings(), today);
    }
}
