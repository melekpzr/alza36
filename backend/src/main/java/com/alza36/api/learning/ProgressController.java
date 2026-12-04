package com.alza36.api.learning;

import com.alza36.model.learning.Progress;
import com.alza36.service.learning.ProgressService;
import com.alza36.shared.web.CurrentUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The progress screen: streak, the last week and accuracy per field. */
@RestController
@RequestMapping("/api/progress")
class ProgressController {

    private final ProgressService progress;

    ProgressController(ProgressService progress) {
        this.progress = progress;
    }

    @GetMapping
    Progress get(CurrentUser user) {
        return progress.of(user.id());
    }
}
