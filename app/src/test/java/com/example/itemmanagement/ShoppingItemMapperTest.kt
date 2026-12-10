package com.example.itemmanagement

import com.example.itemmanagement.data.entity.UrgencyLevel
import com.example.itemmanagement.data.entity.unified.ShoppingDetailEntity
import com.example.itemmanagement.data.entity.unified.UnifiedItemEntity
import com.example.itemmanagement.data.mapper.ShoppingItemMapper
import org.junit.Assert.assertEquals
import org.junit.Test

class ShoppingItemMapperTest {

    @Test
    fun shoppingItemToInventoryPreservesPurchaseChannelAndStoreName() {
        val unifiedItem = UnifiedItemEntity(
            id = 42L,
            name = "牛奶",
            category = "食品"
        )
        val shoppingDetail = ShoppingDetailEntity(
            itemId = 42L,
            shoppingListId = 1L,
            quantity = 2.0,
            quantityUnit = "盒",
            estimatedPrice = 15.0,
            actualPrice = 12.5,
            purchaseChannel = "京东自营",
            storeName = "京东超市"
        )

        val (_, inventoryDetail) = ShoppingItemMapper.shoppingItemToInventory(unifiedItem, shoppingDetail)

        assertEquals("京东自营", inventoryDetail.purchaseChannel)
        assertEquals("京东超市", inventoryDetail.storeName)
        assertEquals(12.5, inventoryDetail.price!!, 0.001)
    }

    @Test
    fun fieldMapToShoppingItemParsesBothEnumNamesAndChineseUrgency() {
        val (_, detailFromEnum) = ShoppingItemMapper.fieldMapToShoppingItem(
            fieldMap = mapOf("名称" to "电池", "紧急程度" to UrgencyLevel.URGENT.name),
            shoppingListId = 1L
        )
        assertEquals(UrgencyLevel.URGENT, detailFromEnum.urgencyLevel)

        val (_, detailFromChinese) = ShoppingItemMapper.fieldMapToShoppingItem(
            fieldMap = mapOf("名称" to "纸巾", "紧急程度" to "非常急需"),
            shoppingListId = 1L
        )
        assertEquals(UrgencyLevel.CRITICAL, detailFromChinese.urgencyLevel)
    }
}
