package com.hatirla.learning.web;

import com.hatirla.learning.FieldSettings;
import com.hatirla.learning.MyField;
import com.hatirla.learning.MyFieldsService;
import com.hatirla.shared.web.CurrentUser;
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

/** Ana ekrandaki alanlar ve alan başına ayarlar (bildirim saati, açık/kapalı, günlük soru sayısı). */
@RestController
@RequestMapping("/api/my-fields")
class MyFieldsController {

    record SettingsRequest(@NotNull LocalTime notifyAt, boolean notificationsEnabled,
                           @Min(1) @Max(20) int dailySize) {}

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
