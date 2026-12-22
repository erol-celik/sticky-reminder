package com.sticky.reminder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FieldDraftTest {
    private val draft = FieldDraft()

    @Test
    fun dokunulmayanAlanSenkronlaGeleniGosterirVeKaydetmez() {
        assertEquals("eski", draft.text("eski"))
        assertEquals("yeni", draft.text("yeni"))
        assertNull(draft.take("yeni"))
    }

    @Test
    fun yazilanBirKezKaydedilir() {
        draft.type("abc")
        assertEquals("abc", draft.take("eski"))
        assertNull(draft.take("eski")) // kayıt henüz listeye yansımadı
        assertNull(draft.take("abc"))
    }

    @Test
    fun kaydedildiktenSonraGelenUzakDegisiklikEzilmez() {
        draft.type("abc")
        draft.take("eski")
        assertNull(draft.take("uzaktan"))
    }

    @Test
    fun kayitSurerkenEskiMetneDonusKaydedilir() {
        draft.type("abc")
        draft.take("eski")
        draft.type("eski")
        assertEquals("eski", draft.take("eski"))
    }

    @Test
    fun sifirlaninca() {
        draft.type("")
        draft.reset()
        assertEquals("eski", draft.text("eski"))
        assertNull(draft.take("eski"))
    }
}
