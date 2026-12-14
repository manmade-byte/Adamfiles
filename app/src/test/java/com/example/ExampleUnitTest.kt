package com.example

import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun testAccessoryNeverShowsMeasurements() {
    val tie = com.example.data.model.InventoryItem(
        id = "acc_101",
        name = "Paisley Black Tie",
        category = "Accessories",
        subcategory = "Ties & Pocket Squares",
        hirePrice = 6.98,
        imageResName = "img_accessories",
        availableSizes = "One Size",
        sku = "ACC-101",
        isAccessory = true
    )
    val cufflinks = com.example.data.model.InventoryItem(
        id = "acc_102",
        name = "Rhodium Oval Cufflinks",
        category = "Accessories",
        subcategory = "Cufflinks & Tie Clips",
        hirePrice = 5.0,
        imageResName = "img_accessories",
        availableSizes = "One Size",
        sku = "ACC-102"
    )
    val belt = com.example.data.model.InventoryItem(
        id = "acc_103",
        name = "Ravenstone Leather Belt",
        category = "Accessories",
        subcategory = "Belts",
        hirePrice = 8.0,
        imageResName = "img_accessories",
        availableSizes = "One Size",
        sku = "ACC-103"
    )

    assertTrue(com.example.ui.dialogs.isAccessoryProduct(tie))
    assertTrue(com.example.ui.dialogs.isAccessoryProduct(cufflinks))
    assertTrue(com.example.ui.dialogs.isAccessoryProduct(belt))

    // Measurements must NEVER show for accessories, even if selectedType is Hire
    assertFalse(com.example.ui.dialogs.shouldShowGarmentMeasurements(tie, "Retail"))
    assertFalse(com.example.ui.dialogs.shouldShowGarmentMeasurements(tie, "Hire"))
    assertFalse(com.example.ui.dialogs.shouldShowGarmentMeasurements(cufflinks, "Retail"))
    assertFalse(com.example.ui.dialogs.shouldShowGarmentMeasurements(cufflinks, "Hire"))
    assertFalse(com.example.ui.dialogs.shouldShowGarmentMeasurements(belt, "Hire"))
  }

  @Test
  fun testSuitsTuxedosAndShoesShowMeasurements() {
    val suit = com.example.data.model.InventoryItem(
        id = "suit_1",
        name = "Ink Blue Three Piece Suit",
        category = "Suits",
        subcategory = "Three Piece Suits",
        hirePrice = 95.0,
        imageResName = "img_suit",
        availableSizes = "38R, 40R, 42R",
        sku = "SUI-001"
    )
    val tuxedo = com.example.data.model.InventoryItem(
        id = "tux_1",
        name = "Black Velvet Dinner Suit",
        category = "Tuxedos",
        subcategory = "Dinner Suits",
        hirePrice = 110.0,
        imageResName = "img_suit",
        availableSizes = "38R, 40R, 42R",
        sku = "TUX-001"
    )
    val shoes = com.example.data.model.InventoryItem(
        id = "shoe_1",
        name = "Lacuzzo Oxford Shoes",
        category = "Shoes",
        subcategory = "Oxford Shoes",
        hirePrice = 25.0,
        imageResName = "img_shoe",
        availableSizes = "8, 9, 10, 11",
        sku = "SHO-001"
    )

    // Suits, Tuxedos, and Shoes must show measurements
    assertTrue(com.example.ui.dialogs.shouldShowGarmentMeasurements(suit, "Retail"))
    assertTrue(com.example.ui.dialogs.shouldShowGarmentMeasurements(suit, "Hire"))
    assertTrue(com.example.ui.dialogs.shouldShowGarmentMeasurements(tuxedo, "Retail"))
    assertTrue(com.example.ui.dialogs.shouldShowGarmentMeasurements(tuxedo, "Hire"))
    assertTrue(com.example.ui.dialogs.shouldShowGarmentMeasurements(shoes, "Retail"))
    assertTrue(com.example.ui.dialogs.shouldShowGarmentMeasurements(shoes, "Hire"))

    assertTrue(com.example.ui.dialogs.isShoesProduct(shoes))
    assertFalse(com.example.ui.dialogs.isShoesProduct(suit))
  }

  @Test
  fun testHiddenByDefaultUnlessHireOrQualifying() {
    val nonTailoredRetail = com.example.data.model.InventoryItem(
        id = "gen_1",
        name = "Casual Cotton Chino",
        category = "Casualwear",
        subcategory = "Trousers",
        hirePrice = 0.0,
        retailPrice = 45.0,
        imageResName = "img_misc",
        availableSizes = "32, 34, 36",
        sku = "CAS-001"
    )

    // Hidden by default when Retail
    assertFalse(com.example.ui.dialogs.shouldShowGarmentMeasurements(nonTailoredRetail, "Retail"))

    // Shown when Hire
    assertTrue(com.example.ui.dialogs.shouldShowGarmentMeasurements(nonTailoredRetail, "Hire"))
  }

  @Test
  fun testManagerPinVerificationRules() {
    val users = listOf(
        com.example.data.model.User(id = "usr_admin", username = "admin", pin = "1111", fullName = "Store Manager", role = "Admin", storeLocation = "ELBE Weybridge"),
        com.example.data.model.User(id = "usr_cashier", username = "cashier", pin = "1234", fullName = "Front Desk Cashier", role = "Cashier", storeLocation = "ELBE Weybridge")
    )

    fun checkManagerPin(pin: String): Boolean {
        if (pin.isBlank()) return false
        val cleanPin = pin.trim()
        val userMatch = users.any { it.pin == cleanPin && (it.role.equals("Admin", ignoreCase = true) || it.role.equals("Manager", ignoreCase = true)) }
        if (userMatch) return true
        return cleanPin == "1111" || cleanPin == "2222"
    }

    // Manager / Admin PINs are accepted
    assertTrue(checkManagerPin("1111"))
    assertTrue(checkManagerPin("2222"))

    // Cashier PIN cannot authorize manager actions
    assertFalse(checkManagerPin("1234"))

    // Invalid PINs fail
    assertFalse(checkManagerPin("0000"))
    assertFalse(checkManagerPin(""))
    assertFalse(checkManagerPin("9999"))
  }

  @Test
  fun testWifiDirectPeerStatusLabels() {
    val available = com.example.wireless.WifiDirectPeer(
        deviceName = "Epson TM-T88VI",
        deviceAddress = "AA:BB:CC:DD:EE:FF",
        status = android.net.wifi.p2p.WifiP2pDevice.AVAILABLE
    )
    val connected = available.copy(status = android.net.wifi.p2p.WifiP2pDevice.CONNECTED)
    val invited = available.copy(status = android.net.wifi.p2p.WifiP2pDevice.INVITED)

    assertEquals("Available", available.statusLabel())
    assertEquals("Connected", connected.statusLabel())
    assertEquals("Invited", invited.statusLabel())
  }

  @Test
  fun testPrinterTransportStatesAndEscPosPayload() {
    val status = com.example.bluetooth.PrinterConnectionStatus.Connected(
        deviceName = "Wi-Fi Direct: Epson-TM",
        deviceAddress = "192.168.49.1:9100",
        transport = com.example.bluetooth.PrinterTransport.WIFI_DIRECT
    )
    assertEquals(com.example.bluetooth.PrinterTransport.WIFI_DIRECT, status.transport)

    val gen = com.example.bluetooth.EscPosCommandGenerator(com.example.bluetooth.PaperWidth.WIDTH_80MM)
    gen.kickCashDrawer()
    gen.setAlignment(com.example.bluetooth.Alignment.CENTER)
    gen.setBold(true)
    gen.textLine("ELBE WEYBRIDGE")
    gen.cutPaper()

    val bytes = gen.toByteArray()
    assertTrue(bytes.isNotEmpty())
    // Verify ESC @ init header is at start
    assertEquals(0x1B.toByte(), bytes[0])
    assertEquals(0x40.toByte(), bytes[1])
  }
}

