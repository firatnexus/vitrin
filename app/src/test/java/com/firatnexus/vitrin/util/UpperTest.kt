package com.firatnexus.vitrin.util

import org.junit.Assert.assertEquals
import org.junit.Test

class UpperTest {
    @Test fun turkishRulesOnlyForTurkishText() {
        assertEquals("GÜNCELLEMELER İÇİN", Upper.apply("Güncellemeler için", turkish = true))
        assertEquals("SETTINGS", Upper.apply("Settings", turkish = false))
        assertEquals("FINDING", Upper.apply("finding", turkish = false))
    }

    @Test fun brandsKeepLatinCapitals() {
        assertEquals("XIAOMI · MIUI / HYPEROS", Upper.apply("Xiaomi · MIUI / HyperOS", turkish = true))
        assertEquals("GITHUB'DA AÇ", Upper.apply("GitHub'da aç", turkish = true))
        assertEquals("VITRIN İLE", Upper.apply("Vitrin ile", turkish = true))
        assertEquals("REDMI VE POCO", Upper.apply("Redmi ve POCO", turkish = true))
    }
}
