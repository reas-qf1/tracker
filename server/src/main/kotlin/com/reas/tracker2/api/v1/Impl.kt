package com.reas.tracker2.api.v1

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.reas.tracker2.BadRequest
import com.reas.tracker2.ClientPrincipal
import com.reas.tracker2.Conflict
import com.reas.tracker2.Unauthorized
import com.reas.tracker2.api.v1.primitives.ScrobbleV1
import com.reas.tracker2.api.v1.primitives.SubmitUnitV1
import com.reas.tracker2.api.v1.routes.TokenResponseV1
import com.reas.tracker2.database.AuthRepository
import com.reas.tracker2.internalsServer.LocalServer
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.*
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class ApiV1Impl : KoinComponent {
    val authRepository: AuthRepository by inject()
    val server: LocalServer by inject()

    lateinit var jwtSecret: String
    lateinit var jwtIssuer: String
    lateinit var jwtAudience: String

    private fun isValidName(s: String): Boolean = s.matches(Regex("^[a-zA-Z0-9_.\\-]*$"))

    fun setJwtParameters(secret: String, issuer: String, audience: String) {
        jwtSecret = secret
        jwtIssuer = issuer
        jwtAudience = audience
    }

    private fun issueToken(expiryPeriod: Duration, vararg claims: Pair<String, String>): String {
        val j = JWT
            .create()
            .withAudience(jwtAudience)
            .withIssuer(jwtIssuer)
            .withExpiresAt(Date(System.currentTimeMillis() + expiryPeriod.inWholeMilliseconds))
        for ((name, value) in claims) {
            j.withClaim(name, value)
        }
        return j.sign(Algorithm.HMAC256(jwtSecret))
    }

    fun register(username: String, password: String): TokenResponseV1 {
        if (!isValidName(username)) {
            throw BadRequest("invalid username")
        }
        try {
            authRepository.addUser(username, password)
        } catch (e: AuthRepository.UserAlreadyExistsException) {
            throw Conflict(e.message)
        }
        return login(username, password)
    }

    fun login(username: String, password: String): TokenResponseV1 {
        if (!authRepository.validate(username, password)) {
            throw Unauthorized("username or password are incorrect")
        }

        return TokenResponseV1(issueToken(1.hours, "username" to username))
    }

    fun getClients(username: String): List<String> = authRepository.getClients(username)

    fun addClient(username: String, clientName: String) {
        if (!isValidName(clientName)) {
            throw BadRequest("invalid client name")
        }
        authRepository.addClient(username, clientName)
    }

    fun deleteClient(username: String, clientName: String) {
        authRepository.deleteClient(username, clientName)
    }

    fun getTokens(username: String, clientName: String): List<TokenInfoV1> {
        val tokens = authRepository.getTokens(username, clientName)
        return tokens.map {
            TokenInfoV1(it.prefix, it.hash.toHexString(), it.createdAt, it.expiresAt)
        }
    }

    fun addToken(username: String, clientName: String, expiresAt: Instant?): TokenResponseV1 {
        if (!authRepository.clientExists(username, clientName)) {
            authRepository.addClient(username, clientName)
        }
        return TokenResponseV1(authRepository.addToken(username, clientName, expiresAt ?: Instant.DISTANT_FUTURE))
    }

    fun deleteAllTokens(username: String, clientName: String) {
        authRepository.deleteAllTokens(username, clientName)
    }

    fun deleteToken(username: String, token: String) {
        authRepository.deleteToken(username, token)
    }

    fun deleteTokenByHash(username: String, hash: ByteArray) {
        authRepository.deleteTokenByHash(username, hash)
    }

    suspend fun submit(events: List<SubmitUnitV1>, client: ClientPrincipal): List<ScrobbleV1> =
        server.submit(events.map { it.toEvent(client.username, client.clientName) }).map { ScrobbleV1.from(it) }

    suspend fun submitManual(events: List<SubmitUnitV1>, client: ClientPrincipal): List<ScrobbleV1> =
        server.submitManual(events.map { it.toScrobble(client.username, client.clientName) }).map { ScrobbleV1.from(it) }
}
