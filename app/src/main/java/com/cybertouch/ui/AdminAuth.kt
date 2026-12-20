package com.cybertouch.ui

import java.security.MessageDigest

/**
 * Device-local admin credential check. The account is an offline easter egg / personal
 * admin mode, not a remote security boundary: the password is stored only as a salted
 * SHA-256 digest and nothing is sent anywhere.
 */
object AdminAuth {

    const val USERNAME = "Aizen"

    private const val SALT = "cyber-touch-admin-2026"
    private const val HASH = "8ec6cc6b4fb4d99821381625a8578f6b7e2aab9243d211e12b21dc9857626b39"

    fun verify(username: String, password: String): Boolean {
        if (username.trim() != USERNAME) return false
        val digest = sha256(SALT + password)
        return constantTimeEquals(digest, HASH)
    }

    private fun sha256(value: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) diff = diff or (a[i].code xor b[i].code)
        return diff == 0
    }
}
