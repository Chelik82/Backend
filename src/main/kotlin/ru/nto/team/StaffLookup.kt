package ru.nto.team

object StaffLookup {
    private val CODE_PATTERN = Regex("^[A-Za-z0-9]{4}$")

    fun find(repository: StaffRepository, code: String): Staff {
        if (!CODE_PATTERN.matches(code)) throw ApiException(400, "Invalid code format")
        return repository.findByCode(code) ?: throw ApiException(401, "Unauthorized")
    }
}
