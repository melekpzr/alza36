/**
 * Tüm modüllerin kullandığı altyapı: iş kuyrukları, web katmanı ortakları, hata tipleri, AI istemcisi.
 *
 * <p>OPEN modül: Alt paketleri (messaging, web, error, ai) diğer modüllere açıktır.
 * İş kuralı içermez; yalnızca teknik ortak parçalar buraya konur.
 */
@ApplicationModule(type = ApplicationModule.Type.OPEN)
package com.hatirla.shared;

import org.springframework.modulith.ApplicationModule;
