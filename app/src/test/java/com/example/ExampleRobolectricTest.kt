package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("ELBE POS", appName)
  }

  @Test
  fun `deduct and restore stock in database persists`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val database = androidx.room.Room.inMemoryDatabaseBuilder(
      context,
      com.example.data.local.PosDatabase::class.java
    ).allowMainThreadQueries().build()

    val dao = database.posDao()
    val testItem = com.example.data.model.InventoryItem(
      id = "test_suit_1",
      name = "Men's Suit 2 Piece Double Breasted Anthracite",
      category = "Suits",
      subcategory = "Two Piece Suits",
      hirePrice = 120.0,
      stockLevel = 5,
      imageResName = "img_suit_ink_blue_1785379104461",
      availableSizes = "38R, 40R, 42R",
      sku = "TEST-001"
    )

    dao.insertInventoryItem(testItem)
    assertEquals(5, dao.getInventoryItemsList().first().stockLevel)

    // Deduct stock upon purchase or hire
    dao.deductStockForItem(itemId = "test_suit_1", name = testItem.name, quantity = 2)
    val afterDeduct = dao.getInventoryItemsList().first()
    assertEquals(3, afterDeduct.stockLevel)

    // Deduct again down to zero (never negative)
    dao.deductStockForItem(itemId = "test_suit_1", name = testItem.name, quantity = 10)
    val atZero = dao.getInventoryItemsList().first()
    assertEquals(0, atZero.stockLevel)

    // Restore stock upon rental return (+1)
    dao.restoreStockForItem(itemId = "test_suit_1", name = testItem.name, quantity = 1)
    val restored = dao.getInventoryItemsList().first()
    assertEquals(1, restored.stockLevel)

    database.close()
  }
}
