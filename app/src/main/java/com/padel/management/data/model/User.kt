package com.padel.management.data.model

data class User(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val birthdate: Long = 0L,
    val role: String = UserRole.PLAYER
)

object UserRole {
    const val PLAYER = "player"
    const val OWNER = "owner"
}
