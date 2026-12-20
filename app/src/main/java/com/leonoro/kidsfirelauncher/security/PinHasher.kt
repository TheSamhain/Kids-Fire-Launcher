package com.leonoro.kidsfirelauncher.security

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Hash do PIN (doc/seguranca.md): PBKDF2WithHmacSHA256 com salt aleatório.
 * O PIN nunca é guardado nem logado; só o hash, o salt e o número de iterações.
 *
 * Kotlin puro + javax.crypto (existe no Android e na JVM), então roda no teste de JVM.
 */
object PinHasher {

    /** PIN de 6 dígitos (proposta de seguranca.md, aguarda confirmação do dono). */
    const val PIN_LENGTH = 6

    /**
     * Iterações padrão. Alvo de seguranca.md: < 500 ms por verificação no stick.
     * Valor inicial; medir no aparelho e ajustar (fica salvo junto do hash).
     */
    const val DEFAULT_ITERATIONS = 60_000

    private const val SALT_BYTES = 16
    private const val KEY_BITS = 256

    fun isWellFormed(pin: String): Boolean = pin.length == PIN_LENGTH && pin.all { it in '0'..'9' }

    fun newSalt(random: SecureRandom = SecureRandom()): ByteArray = ByteArray(SALT_BYTES).also(random::nextBytes)

    fun hash(pin: String, salt: ByteArray, iterations: Int = DEFAULT_ITERATIONS): ByteArray {
        val chars = pin.toCharArray()
        val spec = PBEKeySpec(chars, salt, iterations, KEY_BITS)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            // Apaga o PIN da memória assim que possível.
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }

    /** Compara em tempo constante para não vazar informação pelo tempo de resposta. */
    fun verify(pin: String, salt: ByteArray, iterations: Int, expected: ByteArray): Boolean =
        isWellFormed(pin) && MessageDigest.isEqual(hash(pin, salt, iterations), expected)
}
