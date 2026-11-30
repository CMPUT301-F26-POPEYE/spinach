package com.example.spinach

import android.content.Context
import android.provider.Settings

// This code was produced partly by Claude Sonnet 5.5, 2/11/2026 over the prompt "How can I implement this CRC card in the wiki?"

/**
*User
* Represents a person using the app. User is identified by their account, and can choose to trust devices for login.
* Stores user contact info, notification preference, roles they can be. A single user can be an owner/entrant/admin and can switch between the roles.
 *
 * Collaborators: Notification, Reservation, Lottery, Campsite. A user does not hold
 * these. Each of them stores the user's ID instead, and `UserRepository` looks them
 * up (getNotifications, getReservations, getJoinedLotteries, getOwnedCampsites).
*
* To cover: US 01.09.01, US 01.07.03, US 01.10.01, US 03.11.01, user info and object
* @constructor Creates a new User object.
* @property id The account's Firebase Auth uid. Acts as the user's ID.
* @property username The name the user logs in with. Stored in lowercase.
* @property name User's name.
* @property email User's email.
* @property phoneNumber User's phone number (optional)
* @property notificationsEnabled Whether the user wants to receive notifications (US 01.10.01).
* @property roles All roles this user is allowed to act as. Everyone is an ENTRANT by default.
* @property activeRole The role this user is currently acting as.
* @property trustedDeviceIds Devices that can skip the password (US 01.09.01).
* @property profileImage The user's profile picture as Base64 JPEG text made by [ProfileImage.encode],
* or null for no picture. Set, replaced and cleared from the profile screen.
* @property accessibility Text size, contrast and motion settings (US 01.15.01).
*
 */
class User (
    var id: String = "",
    var username: String = "",
    var name: String = "",
    var email: String? = null,
    var phoneNumber: String? = null,
    var notificationsEnabled: Boolean = false,
    var roles: MutableList<Role> = mutableListOf(Role.ENTRANT),
    var activeRole: Role = Role.ENTRANT,
    var trustedDeviceIds: MutableList<String> = mutableListOf(),
    var profileImage: String? = null,
    var accessibility: AccessibilitySettings = AccessibilitySettings(),
    ) {

        /** Roles a single user can act as (US 03.11.01). */
        enum class Role {
            ENTRANT,
            OWNER,
            ADMIN
        }

        // -------------------------------------------------------------- profile

        /**
         * Updates contact info (US 01.07.03). Returns false and changes nothing if
         * the name is empty or a non-empty email is malformed.
         * If validation fails, nothing is changed.
         *
         * @param name The new display name. Must not be `null` or blank.
         * @param email The new email, or `null`/blank to clear it. Must be valid if non-blank.
         * @param phoneNumber The new phone number, or `null`/blank to clear it.
         * @return `true` if the profile was updated, `false` if validation failed.
         *
         */
        fun updateProfile(name: String?, email: String?, phoneNumber: String?): Boolean {
            if (name.isNullOrBlank()) return false
            if (!email.isNullOrBlank() && !isValidEmail(email)) return false

            this.name = name.trim()
            this.email = email?.trim()?.takeIf { it.isNotEmpty() }
            this.phoneNumber = phoneNumber?.trim()?.takeIf { it.isNotEmpty() }
            return true
        }

        /**
         * Clears the personal info on this object (US 01.08.01).
         * Wipes only the current in-memory object. Does not affect the database.
         *
         */
        fun clearProfile() {
            name = ""
            email = null
            phoneNumber = null
            notificationsEnabled = false
            profileImage = null
            accessibility = AccessibilitySettings()
        }

        // ---------------------------------------------------------------- roles
    /**
     * Checks if this user has a certain role.
     * @param role The role to check for.
     */
    fun hasRole(role: Role): Boolean = role in roles

    /** Grants a role to this user (e.g. when they register as an owner).
     * @param role The role to grant.
     */
    fun addRole(role: Role) {
        roles.add(role)
    }

        /** Removes a role. ENTRANT cannot be removed. Falls back to ENTRANT if it was active.
         * @param role The role to remove. */
        fun removeRole(role: Role) {
            if (role == Role.ENTRANT) return
            roles.remove(role)
            if (activeRole == role) activeRole = Role.ENTRANT
        }

        /**
         * Switches which role the user is currently acting as (US 03.11.01).
         * Returns false if the user doesn't hold that role.
         * @param role The role to switch to.
         */
        fun switchRole(role: Role): Boolean {
            if (role !in roles) return false
            activeRole = role
            return true
        }

        /**
         * Makes the ADMIN role match whether the account is listed in the Firestore "admins"
         * collection, which is only changed in the Firebase console (US 03.11.01). An admin
         * can also act as an owner and an entrant. Someone no longer listed loses ADMIN.
         * @param isAdmin Whether the account is listed as an admin.
         * @return `true` if the roles changed and need saving.
         */
        fun syncAdminRole(isAdmin: Boolean): Boolean {
            val before = roles.toList() to activeRole
            if (isAdmin) {
                for (role in listOf(Role.OWNER, Role.ADMIN)) {
                    if (role !in roles) roles.add(role)
                }
            } else {
                removeRole(Role.ADMIN)
            }
            return (roles.toList() to activeRole) != before
        }

        // --------------------------------------------------------------- devices

        /**
         * Checks if this device may skip the password (US 01.09.01).
         * @param deviceId The device's ID, from [readDeviceId].
         */
        fun trustsDevice(deviceId: String): Boolean =
            deviceId.isNotBlank() && deviceId in trustedDeviceIds

        /** Lets this device skip the password.
         * @param deviceId The device's ID, from [readDeviceId].
         */
        fun trustDevice(deviceId: String) {
            if (deviceId.isNotBlank() && deviceId !in trustedDeviceIds) trustedDeviceIds.add(deviceId)
        }

        /** Makes this device use the password again.
         * @param deviceId The device's ID, from [readDeviceId].
         */
        fun untrustDevice(deviceId: String) {
            trustedDeviceIds.remove(deviceId)
        }

        companion object {
            /** What a valid email address looks like. */
            private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$")

            /**
             * Checks whether a string looks like a valid email address.
             *
             * This is a basic format check (something@domain.tld), not a guarantee that
             * the address exists. Surrounding whitespace is ignored.
             *
             * @param email The string to check. May be `null`.
             * @return `true` if [email] is non-null and matches the expected format.
             */
            fun isValidEmail(email: String?): Boolean =
                email != null && EMAIL_REGEX.matches(email.trim())

            /**
             * Reads this device's unique ID so a trusted device can skip the
             * username/password (US 01.09.01).
             * @param context The app's context.
             * @return The device's unique ID.
             */
            fun readDeviceId(context: Context): String =
                Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: ""

            /**
             * Creates the profile for a new account, acting as [role]. Hosts can also
             * book, so an owner keeps ENTRANT, and an admin can also be an owner and
             * entrant (US 03.11.01). Notifications start off until the user turns them
             * on (US 01.10.01).
             * @param id The account's Firebase Auth uid.
             * @param username The name the user logs in with.
             * @param role The role the user is joining as.
             */
            fun newAccount(id: String, username: String, role: Role): User = User(
                id = id,
                username = username,
                notificationsEnabled = false,
                roles = when (role) {
                    Role.ENTRANT -> mutableListOf(Role.ENTRANT)
                    Role.OWNER -> mutableListOf(Role.ENTRANT, Role.OWNER)
                    Role.ADMIN -> mutableListOf(Role.ENTRANT, Role.OWNER, Role.ADMIN)
                },
                activeRole = role
            )
        }
    }

