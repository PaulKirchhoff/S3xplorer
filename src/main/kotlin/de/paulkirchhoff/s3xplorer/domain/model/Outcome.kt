package de.paulkirchhoff.s3xplorer.domain.model

/**
 * A two-track result type for operations that either yield a value [V]
 * or a domain-level error [E]. We intentionally do not use [kotlin.Result]
 * because that type is Throwable-based and would encourage leaking raw
 * SDK exceptions across the hexagonal boundary.
 */
sealed interface Outcome<out V, out E> {
    data class Ok<out V>(val value: V) : Outcome<V, Nothing>
    data class Err<out E>(val error: E) : Outcome<Nothing, E>

    companion object {
        fun <V> ok(value: V): Outcome<V, Nothing> = Ok(value)
        fun <E> err(error: E): Outcome<Nothing, E> = Err(error)
    }
}

inline fun <V, E, R> Outcome<V, E>.fold(
    onOk: (V) -> R,
    onErr: (E) -> R,
): R = when (this) {
    is Outcome.Ok -> onOk(value)
    is Outcome.Err -> onErr(error)
}

inline fun <V, E, V2> Outcome<V, E>.map(transform: (V) -> V2): Outcome<V2, E> =
    when (this) {
        is Outcome.Ok -> Outcome.Ok(transform(value))
        is Outcome.Err -> this
    }

inline fun <V, E, V2> Outcome<V, E>.flatMap(transform: (V) -> Outcome<V2, E>): Outcome<V2, E> =
    when (this) {
        is Outcome.Ok -> transform(value)
        is Outcome.Err -> this
    }
