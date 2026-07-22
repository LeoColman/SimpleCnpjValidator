/*
 * Copyright 2024 Leonardo Colman Lopes
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package br.com.colman.simplecnpjvalidator

import io.kotest.property.Arb
import io.kotest.property.arbitrary.arbitrary
import io.kotest.property.arbitrary.element
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.next

private val NumericCnpjEdgecases = listOf(
    "00000000000191",
    "60542797000180",
    "94540565000105",
    "01626036000148",
    "53980815000140",
    "94572462000127",
    "15264719000107"
)

private val AlphanumericCnpjEdgecases = listOf(
    "12ABC34501DE35", // Official example from the Serpro/Receita Federal documentation
    "ZZZZZZZZZZZZ62",
    "AAAAAAAAAAAA45",
    "A0000000000032",
    "0000000000AZ80"
)

/**
 * Generates CNPJs in the alphanumeric format that came into effect in July 2026.
 *
 * The first twelve characters are digits or uppercase letters, the last two are the numeric verification digits.
 */
val ValidCnpjGenerator = arbitrary(
    edgecases = NumericCnpjEdgecases + AlphanumericCnpjEdgecases
) {
    List(CNPJ_BASE_LENGTH) { randomCnpjCharacter() }.withVerificationDigits()
}

/**
 * Generates CNPJs in the legacy fully numeric format, to guarantee backwards compatibility.
 */
val ValidNumericCnpjGenerator = arbitrary(
    edgecases = NumericCnpjEdgecases
) {
    List(CNPJ_BASE_LENGTH) { randomDigit() }.withVerificationDigits()
}

/**
 * Appends the two verification digits to the twelve base characters, mirroring the ASCII-48 algorithm.
 */
fun List<Char>.withVerificationDigits(): String {
    val values = map { it.code - ASCII_OFFSET }
    val firstVerifierDigit = values.firstVerifierDigit()
    val secondVerifierDigit = values.secondVerifierDigit(firstVerifierDigit)

    return joinToString(separator = "") + "$firstVerifierDigit" + "$secondVerifierDigit"
}

private fun List<Int>.firstVerifierDigit(): Int {
    val weights = listOf(5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2)
    return calculateVerifierDigit(weights, this)
}

private fun List<Int>.secondVerifierDigit(firstVerifierDigit: Int): Int {
    val weights = listOf(6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2)
    return calculateVerifierDigit(weights, this + firstVerifierDigit)
}

private fun calculateVerifierDigit(weights: List<Int>, values: List<Int>): Int {
    var total = 0
    values.forEachIndexed { index, i ->
        total += i * weights[index]
    }

    val divisionRemainder = total % 11
    return if (divisionRemainder < 2) 0 else 11 - divisionRemainder
}

private const val CNPJ_BASE_LENGTH = 12
private const val ASCII_OFFSET = 48

private val CnpjCharacters = ('0'..'9') + ('A'..'Z')

private fun randomDigit() = Arb.int(0, 9).next().digitToChar()
private fun randomCnpjCharacter() = Arb.element(CnpjCharacters).next()
