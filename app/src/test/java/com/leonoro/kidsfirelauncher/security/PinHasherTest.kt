package com.leonoro.kidsfirelauncher.security

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Testes do hash do PIN (doc/seguranca.md, regra 4 do AGENTS.md).
 * Usam poucas iterações só para o teste ser rápido; o app usa DEFAULT_ITERATIONS.
 */
class PinHasherTest {

    private val iterations = 1_000
    private val salt = ByteArray(16) { it.toByte() }

    // O quê: o PIN certo confere e o errado não.
    // Por quê: é a única barreira entre a criança e a configuração (RF-06).
    @Test
    fun verifiesOnlyTheRightPin() {
        val stored = PinHasher.hash("123456", salt, iterations)
        assertTrue(PinHasher.verify("123456", salt, iterations, stored))
        assertFalse(PinHasher.verify("123457", salt, iterations, stored))
    }

    // O quê: o mesmo PIN com salts diferentes gera hashes diferentes.
    // Por quê: sem salt, um hash vazado poderia ser comparado com uma tabela pronta.
    @Test
    fun saltChangesTheHash() {
        val other = ByteArray(16) { (it + 1).toByte() }
        val a = PinHasher.hash("123456", salt, iterations)
        val b = PinHasher.hash("123456", other, iterations)
        assertFalse(a.contentEquals(b))
    }

    // O quê: o hash não contém o PIN em texto.
    // Por quê: o PIN nunca pode ficar guardado em claro (regra 4).
    @Test
    fun hashIsNotThePin() {
        val stored = PinHasher.hash("123456", salt, iterations)
        assertFalse(String(stored, Charsets.ISO_8859_1).contains("123456"))
    }

    // O quê: o hash é determinístico para o mesmo PIN, salt e iterações.
    // Por quê: senão o PIN certo não conferiria depois de salvo.
    @Test
    fun hashIsDeterministic() {
        assertArrayEquals(PinHasher.hash("654321", salt, iterations), PinHasher.hash("654321", salt, iterations))
    }

    // O quê: só 6 dígitos numéricos são aceitos.
    // Por quê: PIN de 6 dígitos (proposta de seguranca.md) digitado no teclado numérico da tela.
    @Test
    fun onlySixDigitPinsAreWellFormed() {
        assertTrue(PinHasher.isWellFormed("000000"))
        assertFalse(PinHasher.isWellFormed("12345"))
        assertFalse(PinHasher.isWellFormed("1234567"))
        assertFalse(PinHasher.isWellFormed("12345a"))
        assertFalse(PinHasher.verify("12345", salt, iterations, PinHasher.hash("123456", salt, iterations)))
    }

    // O quê: o salt novo tem 16 bytes e muda a cada chamada.
    // Por quê: salt fixo anularia a proteção.
    @Test
    fun newSaltIsRandom() {
        val a = PinHasher.newSalt()
        val b = PinHasher.newSalt()
        assertTrue(a.size == 16 && !a.contentEquals(b))
    }
}
