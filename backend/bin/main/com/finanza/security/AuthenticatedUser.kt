package com.finanza.security

import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.UserDetails

/**
 * Principal autenticado almacenado en `SecurityContextHolder`.
 * Nunca expone hashes de contraseña ni tokens.
 */
data class AuthenticatedUser(
    val userId: Long,
    val email: String,
    val fullName: String,
    val defaultCurrency: String,
    val timezone: String,
    val deviceId: Long? = null,
    private val passwordHash: String = "",
    private val active: Boolean = true,
    private val accountNonLocked: Boolean = true
) : UserDetails {

    override fun getAuthorities(): Collection<GrantedAuthority> =
        listOf(SimpleGrantedAuthority("ROLE_USER"))

    override fun getPassword(): String = passwordHash

    override fun getUsername(): String = email

    override fun isAccountNonExpired(): Boolean = true

    override fun isAccountNonLocked(): Boolean = accountNonLocked

    override fun isCredentialsNonExpired(): Boolean = true

    override fun isEnabled(): Boolean = active
}
