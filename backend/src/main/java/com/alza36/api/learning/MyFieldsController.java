package com.alza36.api.learning;

import com.alza36.model.learning.FieldSettings;
import com.alza36.model.learning.MyField;
import com.alza36.service.learning.MyFieldsService;
import com.alza36.shared.message.ErrorMessage;
import com.alza36.shared.web.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/** Fields on the home screen and their settings (notification time, on/off, questions per day). */
@RestController
@RequestMapping("/api/my-fields")
class MyFieldsController {

    private static final int MIN_DAILY_SIZE = 1;
    private static final int MAX_DAILY_SIZE = 20;

    record SettingsRequest(@NotNull(message = ErrorMessage.Codes.NOTIFY_TIME_REQUIRED) LocalTime notifyAt,
                           boolean notificationsEnabled,
                           @Min(MIN_DAILY_SIZE) @Max(MAX_DAILY_SIZE) int dailySize) {}

    private final MyFieldsService myFields;

    MyFieldsController(MyFieldsService myFields) {
        this.myFields = myFields;
    }

    @GetMapping
    List<MyField> list(CurrentUser user) {
        return myFields.list(user.id());
    }

    @PutMapping("/{fieldId}/settings")
    MyField updateSettings(CurrentUser user, @PathVariable UUID fieldId, @Valid @RequestBody SettingsRequest request) {
        return myFields.updateSettings(user.id(), fieldId,
                new FieldSettings(request.notifyAt(), request.notificationsEnabled(), request.dailySize()));
    }
}
