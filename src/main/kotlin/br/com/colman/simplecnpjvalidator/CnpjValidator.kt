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
@file:Suppress("MagicNumber")
package br.com.colman.simplecnpjvalidator

import kotlin.math.abs

private const val CNPJ_LENGTH = 14
private const val CNPJ_BASE_LENGTH = 12

/**
 * Offset applied to a character's ASCII code to obtain its value for the verification digit calculation.
 *
 * '0' (ASCII 48) is worth 0, '9' (ASCII 57) is worth 9, 'A' (ASCII 65) is worth 17, 'Z' (ASCII 90) is worth 42.
 */
private const val ASCII_OFFSET = 48

/**
 * Verifies that this String is a CNPJ
 *
 * This function checks if a given string is a CNPJ (Cadastro Nacional da Pessoa Jurídica in Portuguese), which is an
 * identification number issued to Brazilian companies.
 *
 * All strings will first be sanitized, with [charactersToIgnore] chars removed from it (it's usual for the document
 * to come in the form of xx.xxx.xxx/xxxx-yy, which isn't a valid cnpj number), and then they'll be validated according
 * to the CNPJ specification.
 *
 * Since July 2026 the CNPJ is alphanumeric: the first twelve characters may be digits (0-9) or uppercase letters
 * (A-Z), while the last two remain numeric verification digits. Purely numeric CNPJs stay valid, since the
 * verification digit math is a strict superset of the previous one.
 *
 * Lowercase letters are rejected, as the specification defines uppercase letters only.
 *
 * @see [https://pt.wikipedia.org/wiki/Cadastro_Nacional_da_Pessoa_Jur%C3%ADdica#Algoritmo_de_Valida%C3%A7%C3%A3o[carece_de_fontes?]]
 * @see [http://normas.receita.fazenda.gov.br/sijut2consulta/link.action?visao=anotado&idAto=1893]
 * @see [https://www.serpro.gov.br/menu/noticias/videos/calculodvcnpjalfanaumerico.pdf]
 */
fun String.isCnpj(charactersToIgnore: List<Char> = listOf('.', '-', '/')): Boolean {
    val cleanCnpj = this.filterNot { it in charactersToIgnore }
    if (cleanCnpj.isInvalidCNPJSize() || cleanCnpj.containsInvalidCNPJChars()) return false
    return cleanCnpj.hasValidVerificationDigits()
}

/**
 * Verifies that this Long is a CNPJ
 *
 * This function checks if a given string is a CNPJ (Cadastro Nacional da Pessoa Jurídica in Portuguese), which is an
 * identification number issued to Brazilian companies.
 *
 * All strings will first be sanitized, with [charactersToIgnore] chars removed from it (it's usual for the document
 * to come in the form of xx.xxx.xxx/xxxx-yy, which isn't a valid cnpj number), and then they'll be validated according
 * to the CNPJ specification.
 *
 * Only fully numeric CNPJs can be represented as a Long. Use [String.isCnpj] to validate alphanumeric ones.
 *
 * @see [https://pt.wikipedia.org/wiki/Cadastro_Nacional_da_Pessoa_Jur%C3%ADdica#Algoritmo_de_Valida%C3%A7%C3%A3o[carece_de_fontes?]]
 * @see [http://normas.receita.fazenda.gov.br/sijut2consulta/link.action?visao=anotado&idAto=1893]
 */
fun Long.isCnpj() : Boolean {
    val absNumber = abs(this)
    return absNumber.toString().isCnpj()
}

private fun String.isInvalidCNPJSize() = this.length != CNPJ_LENGTH

/*
The first twelve characters are alphanumeric: digits or uppercase letters. The last two are the verification digits,
which remain numeric.

Note the explicit ASCII ranges: Char.isDigit() also accepts non-ASCII digits (Arabic-Indic ٣, for instance), which
would break the ASCII-based value calculation below.
 */
private fun String.containsInvalidCNPJChars(): Boolean {
    val base = substring(0 until CNPJ_BASE_LENGTH)
    val verificationDigits = substring(CNPJ_BASE_LENGTH)

    return base.any { !it.isCnpjCharacter() } || verificationDigits.any { !it.isCnpjDigit() }
}

private fun Char.isCnpjDigit() = this in '0'..'9'
private fun Char.isCnpjCharacter() = isCnpjDigit() || this in 'A'..'Z'

/*
Each character is worth its ASCII code minus 48, so digits keep their numeric value and letters continue the sequence
from 17 (A) to 42 (Z).
 */
private fun Char.cnpjValue() = code - ASCII_OFFSET

// Algorithm from https://www.serpro.gov.br/menu/noticias/videos/calculodvcnpjalfanaumerico.pdf
private fun String.hasValidVerificationDigits(): Boolean {
    val values = substring(0 until CNPJ_BASE_LENGTH).map { it.cnpjValue() }
    val digits = substring(CNPJ_BASE_LENGTH)

    val firstVerificationDigit = values.calculateFirstVerificationDigit()
    val secondVerificationDigit = values.calculateSecondVerificationDigit(firstVerificationDigit)

    return "$firstVerificationDigit$secondVerificationDigit" == digits
}

private fun List<Int>.calculateFirstVerificationDigit(): Int {
    /* Given the 12 CNPJ character values, the first digit calculation works this way:

    There is a weight associated to each index:
    CNPJ first twelve characters - | A | B | C | D | E | F | G | H | I | J | K | L |
    CNPJ index multiplier  -       | 5 | 4 | 3 | 2 | 9 | 8 | 7 | 6 | 5 | 4 | 3 | 2 |

    We will then sum all the values with their multiplier: A * 5 + B * 4 + C * 3 ...
    With that result, the first verifier digit will be calculated with the remainder of (SUM / 11)
    If the remainder is 0 or 1, the digit is ZERO. If it's >=2, the digit is (11 - remainder)
     */
    val firstTwelveValues = this
    val weights = (5 downTo 2) + (9 downTo 2)
    val sum = firstTwelveValues.withIndex().sumOf { (index, element) -> weights[index] * element }

    val remainder = sum % 11
    return if(remainder < 2) 0 else 11 - remainder
}

private fun List<Int>.calculateSecondVerificationDigit(firstVerificationDigit: Int): Int {
    /*
    In a similar way to calculating the first digit, the second digit also works with a table of weights and the values

    However, the first verification digit is added to the values, and the multipliers change a bit

    CNPJ first twelve values + first verification digit - | A | B | C | D | E | F | G | H | I | J | K | L | 1st v.d. |
    CNPJ Index multiplier                               - | 6 | 5 | 4 | 3 | 2 | 9 | 8 | 7 | 6 | 5 | 4 | 3 | 2        |

    And in the same fashion, the sum will be calculated as A * 6 + B * 5 + ... + 1st vd * 2
    The second verification digit uses the same formula:
    remainder = (SUM / 11)
    2nd digit = ZERO if remainder is 0 or 1, 11 - remainder otherwise
     */

    val firstThirteenValues = this + firstVerificationDigit
    val weights = (6 downTo 2) + (9 downTo 2)
    val sum = firstThirteenValues.withIndex().sumOf { (index, element) -> weights[index] * element }

    val remainder = sum % 11
    return if (remainder < 2) 0 else 11 - remainder
}
