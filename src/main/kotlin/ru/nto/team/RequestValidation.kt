package ru.nto.team

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

object RequestValidation {
    private val DATE_TIME_FORMAT: DateTimeFormatter =
        DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss").withResolverStyle(ResolverStyle.STRICT)
    private val PHONE_PATTERN = Regex("^\\+7[0-9]{10}$")

    fun parseDateTime(value: String): LocalDateTime? {
        if (value.isEmpty()) return null
        return try {
            LocalDateTime.parse(value, DATE_TIME_FORMAT)
        } catch (e: Exception) {
            null
        }
    }

    private fun normalize(value: String?): String? = value?.trim()

    /**
     * Validate the employee create-request body and normalize all fields.
     * Throws ValidationException with all field errors if any.
     */
    fun validateCreate(body: CreateRequestBody, now: LocalDateTime): ValidatedCreateRequest {
        val errors = mutableMapOf<String, String>()

        val fullName = normalize(body.fullName)
        if (fullName.isNullOrEmpty()) {
            errors["fullName"] = "Обязательное поле"
        } else if (fullName.length < 5 || fullName.length > 150) {
            errors["fullName"] = "Длина должна быть от 5 до 150 символов"
        }

        val phone = normalize(body.phone)
        if (phone.isNullOrEmpty()) {
            errors["phone"] = "Обязательное поле"
        } else if (!PHONE_PATTERN.matches(phone)) {
            errors["phone"] = "Формат должен быть +7 и ровно десять цифр"
        }

        val organization = normalize(body.organization)
        if (organization != null && organization.length > 150) {
            errors["organization"] = "Не более 150 символов"
        }

        val purpose = normalize(body.purpose)
        if (purpose.isNullOrEmpty()) {
            errors["purpose"] = "Обязательное поле"
        } else if (purpose.length < 5 || purpose.length > 200) {
            errors["purpose"] = "Длина должна быть от 5 до 200 символов"
        }

        var validFrom: LocalDateTime? = null
        val validFromRaw = normalize(body.validFrom)
        if (validFromRaw.isNullOrEmpty()) {
            errors["validFrom"] = "Обязательное поле"
        } else {
            validFrom = parseDateTime(validFromRaw)
            if (validFrom == null) {
                errors["validFrom"] = "Неверный формат даты"
            } else if (validFrom.isBefore(now)) {
                errors["validFrom"] = "Начало не раньше текущего времени"
            }
        }

        var validTo: LocalDateTime? = null
        val validToRaw = normalize(body.validTo)
        if (validToRaw.isNullOrEmpty()) {
            errors["validTo"] = "Обязательное поле"
        } else {
            validTo = parseDateTime(validToRaw)
            if (validTo == null) {
                errors["validTo"] = "Неверный формат даты"
            }
        }

        // Cross-field checks using only successfully parsed values.
        if (validFrom != null && validTo != null) {
            if (!validTo.isAfter(validFrom)) {
                errors["validTo"] = "Должно быть позже начала"
            } else if (validTo.toLocalDate() != validFrom.toLocalDate()) {
                errors["validTo"] = "Должно приходиться на тот же календарный день"
            }
        }

        if (errors.isNotEmpty()) throw ValidationException(errors)

        return ValidatedCreateRequest(
            fullName = fullName!!,
            phone = phone!!,
            organization = organization?.takeIf { it.isNotEmpty() },
            purpose = purpose!!,
            validFrom = validFrom!!,
            validTo = validTo!!,
        )
    }

    fun parseStatusFilter(value: String?): RequestStatus? {
        if (value == null) return null
        return try {
            RequestStatus.valueOf(value)
        } catch (e: Exception) {
            throw ApiException(400, "Invalid status")
        }
    }

    fun validateDecision(body: DecisionBody): Decision {
        val errors = mutableMapOf<String, String>()

        val statusRaw = body.status?.trim()
        if (statusRaw.isNullOrEmpty()) {
            errors["status"] = "Обязательное поле"
        } else {
            val target = try {
                RequestStatus.valueOf(statusRaw)
            } catch (e: Exception) {
                errors["status"] = "Недопустимый статус"
                null
            }
            if (target != null) {
                if (target == RequestStatus.APPROVED) {
                    return Decision(RequestStatus.APPROVED, null)
                } else if (target == RequestStatus.REJECTED) {
                    val comment = body.comment?.trim()
                    if (comment.isNullOrEmpty()) {
                        errors["comment"] = "Обязательное поле"
                    } else if (comment.length > 500) {
                        errors["comment"] = "Не более 500 символов"
                    } else {
                        return Decision(RequestStatus.REJECTED, comment)
                    }
                } else {
                    errors["status"] = "Недопустимый статус"
                }
            }
        }

        throw ValidationException(errors)
    }
}

data class ValidatedCreateRequest(
    val fullName: String,
    val phone: String,
    val organization: String?,
    val purpose: String,
    val validFrom: LocalDateTime,
    val validTo: LocalDateTime,
)

data class Decision(val status: RequestStatus, val comment: String?)
