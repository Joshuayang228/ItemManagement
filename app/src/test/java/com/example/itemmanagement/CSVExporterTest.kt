package com.example.itemmanagement

import com.example.itemmanagement.data.entity.unified.InventoryDetailEntity
import com.example.itemmanagement.data.entity.unified.UnifiedItemEntity
import com.example.itemmanagement.data.relation.ItemWithDetails
import com.example.itemmanagement.export.CSVExporter
import org.junit.Assert.assertTrue
import org.junit.Test

class CSVExporterTest {

    @Test
    fun exportItemsEscapesCommasQuotesAndFormulaInjection() {
        val item = ItemWithDetails(
            unifiedItem = UnifiedItemEntity(
                id = 1L,
                name = "=SUM(A1:A2), \"测试\"",
                category = "办公"
            ),
            inventoryDetail = InventoryDetailEntity(
                itemId = 1L,
                quantity = 1.0,
                unit = "个"
            ),
            photos = emptyList(),
            tags = emptyList()
        )

        val csv = CSVExporter.exportItems(listOf(item))
        assertTrue(
            "Expected formula prefix neutralized and quotes/commas escaped, got:\n$csv",
            csv.contains("\"'=SUM(A1:A2), \"\"测试\"\"\"")
        )
    }
}
