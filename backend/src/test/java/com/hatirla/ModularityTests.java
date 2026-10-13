package com.hatirla;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Modül sınırlarını doğrular: döngüsel bağımlılık yok, kimse başka bir modülün
 * internal paketine erişmiyor. Mikroservise ayırmadan önceki güvencemiz.
 */
class ModularityTests {

    private final ApplicationModules modules = ApplicationModules.of(HatirlaApplication.class);

    @Test
    void verifiesModuleBoundaries() {
        modules.verify();
    }

}
