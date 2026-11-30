package com.example.spinach

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

// This code was produced partly by Claude Opus 5.5, 6/11/2026 over the prompt "I want JUnit tests for the User related classes that were just implemented."
// Only touches this device's own storage, so it needs no network or Firebase.
/** Tests saving accounts on this device. */
@RunWith(AndroidJUnit4::class)
class DeviceAccountStoreTest {
    /** The app's context. */
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    /** The store being tested. */
    private val store = DeviceAccountStore(context)
    /** The first test username. */
    private val first = "store_test_a"
    /** The second test username. */
    private val second = "store_test_b"

    /** The test accounts saved on this device, leaving out any real ones. */
    private fun testAccounts() = store.accounts().filter { it.username in listOf(first, second) }

    /** Removes the test accounts after each test. */
    @After
    fun removeTestAccounts() {
        store.remove(first)
        store.remove(second)
    }

    /** Saved password can be read back. */
    @Test
    fun savedPasswordCanBeReadBack() {
        assertTrue(store.save(first, "Alex", "secret-one"))

        assertEquals("secret-one", store.password(first))
    }

    /** Password is not stored in plain text. */
    @Test
    fun passwordIsNotStoredInPlainText() {
        store.save(first, "Alex", "secret-one")

        val stored = context.getSharedPreferences("device_accounts", 0).getString(first, null)

        assertTrue(stored.orEmpty().isNotEmpty())
        assertFalse(stored.orEmpty().contains("secret-one"))
    }

    /** Several accounts can be registered on one device. */
    @Test
    fun severalAccountsCanBeRegisteredOnOneDevice() {
        store.save(second, "Sam", "secret-two")
        store.save(first, "Alex", "secret-one")

        assertEquals(
            listOf(DeviceAccount(first, "Alex"), DeviceAccount(second, "Sam")),
            testAccounts(),
        )
        assertEquals("secret-one", store.password(first))
        assertEquals("secret-two", store.password(second))
    }

    /** Removing an account leaves the others. */
    @Test
    fun removingAnAccountLeavesTheOthers() {
        store.save(first, "Alex", "secret-one")
        store.save(second, "Sam", "secret-two")

        store.remove(first)

        assertFalse(store.contains(first))
        assertNull(store.password(first))
        assertEquals(listOf(DeviceAccount(second, "Sam")), testAccounts())
    }

    /** Unregistered account has no password. */
    @Test
    fun unregisteredAccountHasNoPassword() {
        assertFalse(store.contains(first))
        assertNull(store.password(first))
    }
}
