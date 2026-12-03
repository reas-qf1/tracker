package com.reas.tracker2

import com.reas.tracker2.api.v1.primitives.ErrorV1
import io.ktor.http.*
import io.ktor.server.plugins.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

open class StatusCodeException(
    val status: HttpStatusCode,
    message: String? = null,
) : Exception(message)

open class Conflict(
    message: String? = null,
) : StatusCodeException(HttpStatusCode.Conflict, message)

open class Unauthorized(
    message: String? = null,
) : StatusCodeException(HttpStatusCode.Unauthorized, message)

open class BadRequest(
    message: String? = null,
) : StatusCodeException(HttpStatusCode.BadRequest, message)

suspend inline fun RoutingContext.wrap(block: RoutingContext.() -> Any?) {
    try {
        val response = block()
        if (response is StatusCodeException) {
            call.respond(response.status, response.toError())
        } else if (response == null || response is Unit) {
            call.respond(HttpStatusCode.OK)
        } else {
            call.respond(HttpStatusCode.OK, response)
        }
    } catch (e: StatusCodeException) {
        call.respond(e.status, e.toError())
    } catch (e: Exception) {
        if (e is CancellationException) {
            currentCoroutineContext().ensureActive()
        }
        call.respond(HttpStatusCode.InternalServerError, e.toError())
    }
}

fun Throwable.toError() =
    ErrorV1(
        error = this.message.orEmpty(),
        // trace = null,
        trace = this.stackTraceToString(),
    )

suspend inline fun <reified T> RoutingCall.parseBody(): T {
    try {
        return this.receive<T>()
    } catch (e: BadRequestException) {
        throw BadRequest(e.cause?.message ?: e.message)
    }
}
