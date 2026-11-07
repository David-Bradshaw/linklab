package ie.ul.cs4297.linklab.security

import ie.ul.cs4297.linklab.auth.UserRepository
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.stereotype.Service

/**
 * Loads user details from MySQL for Spring Security.
 * Week 7 — provided complete, do not modify.
 */
@Service
class LinkLabUserDetailsService(
    private val userRepository: UserRepository
) : UserDetailsService {

    override fun loadUserByUsername(username: String): UserDetails =
        userRepository.findByUsername(username)
            .map { user ->
                org.springframework.security.core.userdetails.User(
                    user.username,
                    user.password,
                    listOf(SimpleGrantedAuthority(user.role))
                )
            }
            .orElseThrow { UsernameNotFoundException("User not found: $username") }
}
