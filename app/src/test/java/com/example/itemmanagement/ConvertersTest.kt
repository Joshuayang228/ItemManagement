package com.example.itemmanagement

import com.example.itemmanagement.data.Converters
import com.example.itemmanagement.data.entity.BorrowStatus
import com.example.itemmanagement.data.entity.WarrantyStatus
import com.example.itemmanagement.data.model.ItemStatus
import com.example.itemmanagement.data.model.OpenStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConvertersTest {

    private val converters = Converters()

    @Test
    fun enumConvertersHandleValidAndUnknownValuesSafely() {
        assertEquals(ItemStatus.IN_STOCK, converters.toItemStatus("IN_STOCK"))
        assertEquals(ItemStatus.IN_STOCK, converters.toItemStatus("UNKNOWN_LEGACY_STATUS"))

        assertEquals(OpenStatus.OPENED, converters.toOpenStatus("OPENED"))
        assertNull(converters.toOpenStatus("INVALID_OPEN_STATUS"))

        assertEquals(WarrantyStatus.ACTIVE, converters.toWarrantyStatus("ACTIVE"))
        assertNull(converters.toWarrantyStatus("BROKEN"))

        assertEquals(BorrowStatus.BORROWED, converters.toBorrowStatus("BORROWED"))
        assertNull(converters.toBorrowStatus("BROKEN"))
    }

    @Test
    fun intListConverterHandlesMalformedJsonSafely() {
        assertEquals(listOf(1, 3, 7), converters.toIntList("[1,3,7]"))
        assertEquals(emptyList<Int>(), converters.toIntList(""))
        assertEquals(emptyList<Int>(), converters.toIntList("{not-a-json-array"))
    }
}
